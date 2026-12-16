package com.moto.gestos

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.provider.Settings
import kotlin.math.abs

class GestureService : Service(), SensorEventListener {
    private lateinit var sm: SensorManager
    private lateinit var cm: CameraManager
    private lateinit var nm: NotificationManager
    private lateinit var prefs: SharedPreferences

    private var camId: String? = null
    private var torchOn = false
    private var wl: PowerManager.WakeLock? = null

    private val chopDetector = ChopDetector()
    private var chopThreshold = Prefs.CHOP_DEFAULT
    private var twistThreshold = Prefs.TWIST_DEFAULT
    private var camEnabled = false
    private var pocketEnabled = false
    private var vibrateEnabled = true

    private var proximityNear = false
    private var gyroRegistered = false
    private var proxRegistered = false

    private var lastSign = 0
    private var lastFlip = 0L
    private var flips = 0
    private var lastTwistTrigger = 0L

    private val torchCb = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == camId) torchOn = enabled
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Prefs.KEY_CHOP_THRESHOLD -> chopThreshold = Prefs.getChopThreshold(this)
            Prefs.KEY_TWIST_THRESHOLD -> twistThreshold = Prefs.getTwistThreshold(this)
            Prefs.KEY_VIBRATE -> vibrateEnabled = Prefs.isVibrateEnabled(this)
            Prefs.KEY_CAM -> {
                camEnabled = Prefs.isCameraEnabled(this)
                updateGyroListener()
                nm.notify(NOTIF_ID, buildNotification())
            }
            Prefs.KEY_POCKET -> {
                pocketEnabled = Prefs.isPocketGuardEnabled(this)
                updateProximityListener()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.prefs(this)
        chopThreshold = Prefs.getChopThreshold(this)
        twistThreshold = Prefs.getTwistThreshold(this)
        camEnabled = Prefs.isCameraEnabled(this)
        pocketEnabled = Prefs.isPocketGuardEnabled(this)
        vibrateEnabled = Prefs.isVibrateEnabled(this)

        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Gestos", NotificationManager.IMPORTANCE_MIN)
        )
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }

        cm = getSystemService(CameraManager::class.java)
        camId = cm.cameraIdList.firstOrNull {
            val c = cm.getCameraCharacteristics(it)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
        cm.registerTorchCallback(torchCb, null)

        // Keeps CPU awake so accelerometer/gyroscope remain responsive with screen off.
        wl = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "motogestos:sensor")
            .apply { acquire() }

        sm = getSystemService(SensorManager::class.java)
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        updateGyroListener()
        updateProximityListener()
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val subtitle = if (camEnabled) {
            "Linterna y cámara activos"
        } else {
            "Doble agitación: linterna"
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_gesture)
            .setContentTitle("Moto Gestos activo")
            .setContentText(subtitle)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateGyroListener() {
        val gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return
        if (camEnabled && !gyroRegistered) {
            sm.registerListener(this, gyro, SensorManager.SENSOR_DELAY_GAME)
            gyroRegistered = true
        } else if (!camEnabled && gyroRegistered) {
            sm.unregisterListener(this, gyro)
            gyroRegistered = false
            flips = 0
            lastSign = 0
        }
    }

    private fun updateProximityListener() {
        val prox = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (pocketEnabled && prox != null && !proxRegistered) {
            sm.registerListener(this, prox, SensorManager.SENSOR_DELAY_NORMAL)
            proxRegistered = true
        } else if ((!pocketEnabled || prox == null) && proxRegistered) {
            if (prox != null) sm.unregisterListener(this, prox)
            proxRegistered = false
            proximityNear = false
        }
        if (!pocketEnabled) {
            proximityNear = false
        }
    }

    override fun onSensorChanged(e: SensorEvent) {
        val now = SystemClock.elapsedRealtime()
        when (e.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                proximityNear = e.values[0] < minOf(e.sensor.maximumRange, 5f)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val res = chopDetector.process(e.values, now, chopThreshold)
                if (res.triggered && !(pocketEnabled && proximityNear)) {
                    toggleTorch()
                }
            }
            Sensor.TYPE_GYROSCOPE -> {
                if (now - lastTwistTrigger < 1400L) return
                val w = e.values[1]
                if (abs(w) > twistThreshold) {
                    val s = if (w > 0) 1 else -1
                    if (s != lastSign) {
                        flips = if (now - lastFlip < 500L) flips + 1 else 1
                        lastSign = s
                        lastFlip = now
                        if (flips >= 4) {
                            flips = 0
                            lastTwistTrigger = now
                            if (!(pocketEnabled && proximityNear)) {
                                openCamera()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun toggleTorch() {
        val id = camId ?: return
        try {
            cm.setTorchMode(id, !torchOn)
            buzz()
        } catch (_: Exception) {
        }
    }

    private fun openCamera() {
        if (!Settings.canDrawOverlays(this)) return
        buzz()
        startActivity(
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    @Suppress("DEPRECATION")
    private fun buzz() {
        if (!vibrateEnabled) return
        val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator ?: return
        v.vibrate(VibrationEffect.createOneShot(40, 255))
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, s: Int) = START_STICKY

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        sm.unregisterListener(this)
        cm.unregisterTorchCallback(torchCb)
        wl?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "g"
        private const val NOTIF_ID = 1
    }
}
