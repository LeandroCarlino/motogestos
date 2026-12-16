package com.moto.gestos

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import kotlin.math.abs

class MainActivity : Activity(), SensorEventListener {
    private val cBg = Color.parseColor("#0B0E14")
    private val cCard = Color.parseColor("#151A24")
    private val cCardInner = Color.parseColor("#101520")
    private val cBorder = Color.parseColor("#232B3A")
    private val cDivider = Color.parseColor("#1E2636")
    private val cText = Color.parseColor("#F8FAFC")
    private val cMuted = Color.parseColor("#94A3B8")
    private val cAmber = Color.parseColor("#FFB300")
    private val cAmberSoft = Color.parseColor("#26FFB300")
    private val cAmberBorder = Color.parseColor("#73FFB300")
    private val cCyan = Color.parseColor("#38BDF8")
    private val cCyanSoft = Color.parseColor("#2438BDF8")
    private val cGreen = Color.parseColor("#22C55E")
    private val cGreenSoft = Color.parseColor("#2222C55E")
    private val cSlatePill = Color.parseColor("#1E2534")

    private lateinit var sensorManager: SensorManager
    private var accelSensor: Sensor? = null
    private val liveDetector = ChopDetector()

    private lateinit var heroCard: LinearLayout
    private lateinit var heroIconBg: LinearLayout
    private lateinit var heroIcon: ImageView
    private lateinit var heroTitle: TextView
    private lateinit var heroSubtitle: TextView
    private lateinit var masterSwitch: Switch

    private lateinit var chopBadge: TextView
    private lateinit var chopSeekBar: SeekBar
    private lateinit var forceMeter: ForceMeterView
    private lateinit var peakLabel: TextView
    private val presetChips = mutableListOf<Pair<Float, TextView>>()

    private lateinit var camSwitch: Switch
    private lateinit var camSettingsGroup: LinearLayout
    private lateinit var twistBadge: TextView
    private lateinit var twistSeekBar: SeekBar

    private lateinit var batteryBadge: TextView
    private lateinit var overlayBadge: TextView
    private var notifBadge: TextView? = null

    private var triggeredBannerUntil = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SensorManager::class.java)
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(cBg)
            isVerticalScrollBarEnabled = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
        }

        root.setOnApplyWindowInsetsListener { v, insets ->
            val top: Int
            val bottom: Int
            val left: Int
            val right: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                top = bars.top
                bottom = bars.bottom
                left = bars.left
                right = bars.right
            } else {
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottom = insets.systemWindowInsetBottom
                @Suppress("DEPRECATION")
                left = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                right = insets.systemWindowInsetRight
            }
            v.setPadding(dp(18) + left, dp(16) + top, dp(18) + right, dp(28) + bottom)
            insets
        }

        root.addView(buildHeader())
        root.addView(space(16))
        root.addView(buildHeroCard())
        root.addView(space(14))
        root.addView(buildFlashlightCard())
        root.addView(space(14))
        root.addView(buildOptionsCard())
        root.addView(space(14))
        root.addView(buildCameraCard())
        root.addView(space(14))
        root.addView(buildPermissionsCard())
        root.addView(space(16))
        root.addView(TextView(this).apply {
            text = "Inicio automático activado al reiniciar el dispositivo"
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
        })

        scroll.addView(root)
        setContentView(scroll)

        refreshHeroState(Prefs.isEnabled(this))
        refreshChopUi(Prefs.getChopThreshold(this), updateSeekBar = true)
        refreshTwistUi(Prefs.getTwistThreshold(this), updateSeekBar = true)
        refreshPermissionBadges()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionBadges()
        liveDetector.reset()
        forceMeter.resetMeter()
        accelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshPermissionBadges()
    }

    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val now = SystemClock.elapsedRealtime()
        val threshold = Prefs.getChopThreshold(this)
        val res = liveDetector.process(e.values, now, threshold)
        forceMeter.updateSample(res.magnitude, res.triggered)

        if (res.triggered) {
            triggeredBannerUntil = now + 1300L
        }

        if (now < triggeredBannerUntil) {
            peakLabel.text = "¡Gesto detectado!"
            peakLabel.setTextColor(cGreen)
        } else {
            val peak = forceMeter.peakForce
            peakLabel.text = String.format("Pico: %.1f m/s²", peak)
            peakLabel.setTextColor(if (peak >= threshold) cAmber else cMuted)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun buildHeader(): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            val logoBox = iconContainer(R.drawable.ic_flashlight, cAmber, cAmberSoft, 44)
            addView(logoBox)

            val titleCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(8), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

                addView(TextView(context).apply {
                    text = "Moto Gestos"
                    textSize = 23f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                })
                addView(TextView(context).apply {
                    text = "Atajos rápidos con sensores"
                    textSize = 13f
                    setTextColor(cMuted)
                })
            }
            addView(titleCol)

            addView(pillText("v1.1", cMuted, cSlatePill, cBorder))
        }
    }

    private fun buildHeroCard(): View {
        val enabled = Prefs.isEnabled(this)

        heroIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_flashlight)
            imageTintList = ColorStateList.valueOf(if (enabled) cAmber else cMuted)
        }
        heroIconBg = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            addView(heroIcon, LinearLayout.LayoutParams(dp(22), dp(22)))
        }

        heroTitle = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(cText)
        }
        heroSubtitle = TextView(this).apply {
            textSize = 13f
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, dp(10), 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(heroTitle)
            addView(heroSubtitle)
        }

        masterSwitch = styledSwitch(cAmber).apply {
            isChecked = enabled
            setOnCheckedChangeListener { _, isChecked ->
                Prefs.setEnabled(this@MainActivity, isChecked)
                refreshHeroState(isChecked)
                applyServiceState(isChecked)
            }
        }

        heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(heroIconBg)
            addView(textCol)
            addView(masterSwitch)
            setOnClickListener { masterSwitch.toggle() }
        }
        return heroCard
    }

    private fun refreshHeroState(enabled: Boolean) {
        heroCard.background = roundedBox(
            fillColor = if (enabled) Color.parseColor("#191E2A") else cCard,
            strokeColor = if (enabled) cAmberBorder else cBorder,
            radiusDp = 20
        )
        heroIconBg.background = roundedBox(
            fillColor = if (enabled) cAmberSoft else cSlatePill,
            strokeColor = Color.TRANSPARENT,
            radiusDp = 14
        )
        heroIcon.imageTintList = ColorStateList.valueOf(if (enabled) cAmber else cMuted)
        heroTitle.text = if (enabled) "Servicio de gestos activo" else "Servicio en pausa"
        heroSubtitle.text = if (enabled) {
            "Funciona incluso con pantalla apagada"
        } else {
            "Toca para activar la detección"
        }
        heroSubtitle.setTextColor(if (enabled) cAmber else cMuted)
    }

    private fun buildFlashlightCard(): View {
        val card = cardContainer()

        // Card Header
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(iconContainer(R.drawable.ic_flashlight, cAmber, cAmberSoft, 40))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
                addView(TextView(context).apply {
                    text = "Linterna · Doble hachazo"
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                })
                addView(TextView(context).apply {
                    text = "Agita el celular 2 veces seguidas"
                    textSize = 13f
                    setTextColor(cMuted)
                })
            })
        })

        card.addView(space(16))

        // Sensitivity label + live pill
        chopBadge = pillText("", cAmber, cAmberSoft, Color.TRANSPARENT)
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_tune)
                imageTintList = ColorStateList.valueOf(cMuted)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
            })
            addView(TextView(context).apply {
                text = "Sensibilidad"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(cText)
                setPadding(dp(8), 0, dp(8), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(chopBadge)
        })

        card.addView(space(8))

        // SeekBar
        chopSeekBar = styledSeekBar(cAmber).apply {
            max = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val threshold = Prefs.progressToChopThreshold(progress)
                        Prefs.setChopThreshold(this@MainActivity, threshold)
                        refreshChopUi(threshold, updateSeekBar = false)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        card.addView(chopSeekBar)

        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), dp(2), dp(4), 0)
            addView(TextView(context).apply {
                text = "Más firme (menos falsos)"
                textSize = 11.5f
                setTextColor(cMuted)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply {
                text = "Más sensible"
                textSize = 11.5f
                setTextColor(cMuted)
            })
        })

        card.addView(space(14))

        // Preset chips row
        presetChips.clear()
        val presetsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val presets = listOf(
            Prefs.PRESET_FIRM to "Firme",
            Prefs.PRESET_NORMAL to "Normal",
            Prefs.PRESET_SOFT to "Suave"
        )
        presets.forEachIndexed { idx, (presetThreshold, label) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(9), dp(12), dp(9))
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                if (idx > 0) lp.leftMargin = dp(8)
                layoutParams = lp
                setOnClickListener {
                    Prefs.setChopThreshold(this@MainActivity, presetThreshold)
                    refreshChopUi(presetThreshold, updateSeekBar = true)
                }
            }
            presetChips.add(presetThreshold to chip)
            presetsRow.addView(chip)
        }
        card.addView(presetsRow)

        card.addView(space(14))

        // Live calibration meter box
        val meterBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBox(cCardInner, cBorder, 14)
            setPadding(dp(12), dp(12), dp(12), dp(12))

            peakLabel = TextView(context).apply {
                text = "Pico: 0.0 m/s²"
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(cMuted)
            }

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(context).apply {
                    text = "Prueba de gesto en vivo"
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                addView(peakLabel)
            })

            addView(space(8))

            forceMeter = ForceMeterView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(22))
            }
            addView(forceMeter)

            addView(space(6))

            addView(TextView(context).apply {
                text = "Agita el celular y comprueba si la barra supera la línea blanca."
                textSize = 11.5f
                setTextColor(Color.parseColor("#64748B"))
            })
        }
        card.addView(meterBox)

        return card
    }

    private fun refreshChopUi(threshold: Float, updateSeekBar: Boolean) {
        if (updateSeekBar) {
            chopSeekBar.progress = Prefs.chopThresholdToProgress(threshold)
        }
        val label = Prefs.chopLevelLabel(threshold)
        chopBadge.text = String.format("%s · %.0f m/s²", label, threshold)
        forceMeter.threshold = threshold

        presetChips.forEach { (presetVal, chip) ->
            val selected = abs(threshold - presetVal) < 1.2f
            chip.background = roundedBox(
                fillColor = if (selected) cAmberSoft else cSlatePill,
                strokeColor = if (selected) cAmber else cBorder,
                radiusDp = 12
            )
            chip.setTextColor(if (selected) cAmber else cMuted)
        }
    }

    private fun buildOptionsCard(): View {
        val card = cardContainer()

        card.addView(buildToggleRow(
            iconRes = R.drawable.ic_pocket,
            iconColor = cAmber,
            iconBg = cAmberSoft,
            title = "Protección de bolsillo",
            subtitle = "Ignorar gestos si el sensor está tapado",
            checked = Prefs.isPocketGuardEnabled(this),
            onToggle = { Prefs.setPocketGuardEnabled(this, it) }
        ))

        card.addView(divider())

        card.addView(buildToggleRow(
            iconRes = R.drawable.ic_vibrate,
            iconColor = cAmber,
            iconBg = cAmberSoft,
            title = "Vibración al activar",
            subtitle = "Confirmación háptica al detectar un gesto",
            checked = Prefs.isVibrateEnabled(this),
            onToggle = { Prefs.setVibrateEnabled(this, it) }
        ))

        return card
    }

    private fun buildCameraCard(): View {
        val card = cardContainer()
        val camOn = Prefs.isCameraEnabled(this)

        camSwitch = styledSwitch(cCyan).apply {
            isChecked = camOn
            setOnCheckedChangeListener { _, isChecked ->
                Prefs.setCameraEnabled(this@MainActivity, isChecked)
                camSettingsGroup.visibility = if (isChecked) View.VISIBLE else View.GONE
            }
        }

        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(iconContainer(R.drawable.ic_camera, cCyan, cCyanSoft, 40))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(10), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(context).apply {
                    text = "Cámara rápida"
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                })
                addView(TextView(context).apply {
                    text = "Gira la muñeca 2 veces para abrir"
                    textSize = 13f
                    setTextColor(cMuted)
                })
            })
            addView(camSwitch)
            setOnClickListener { camSwitch.toggle() }
        })

        twistBadge = pillText("", cCyan, cCyanSoft, Color.TRANSPARENT)
        twistSeekBar = styledSeekBar(cCyan).apply {
            max = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val t = Prefs.progressToTwistThreshold(progress)
                        Prefs.setTwistThreshold(this@MainActivity, t)
                        refreshTwistUi(t, updateSeekBar = false)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        camSettingsGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (camOn) View.VISIBLE else View.GONE
            addView(space(14))
            addView(divider())
            addView(space(12))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(context).apply {
                    text = "Sensibilidad de giro"
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                addView(twistBadge)
            })
            addView(space(8))
            addView(twistSeekBar)
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(4), dp(2), dp(4), 0)
                addView(TextView(context).apply {
                    text = "Más firme"
                    textSize = 11.5f
                    setTextColor(cMuted)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                addView(TextView(context).apply {
                    text = "Más sensible"
                    textSize = 11.5f
                    setTextColor(cMuted)
                })
            })
        }

        card.addView(camSettingsGroup)
        return card
    }

    private fun refreshTwistUi(threshold: Float, updateSeekBar: Boolean) {
        if (updateSeekBar) {
            twistSeekBar.progress = Prefs.twistThresholdToProgress(threshold)
        }
        val label = Prefs.twistLevelLabel(threshold)
        twistBadge.text = String.format("%s · %.1f rad/s", label, threshold)
    }

    private fun buildPermissionsCard(): View {
        val card = cardContainer()

        card.addView(TextView(this).apply {
            text = "PERMISOS RECOMENDADOS"
            textSize = 11.5f
            letterSpacing = 0.08f
            setTypeface(null, Typeface.BOLD)
            setTextColor(cMuted)
        })
        card.addView(space(10))

        batteryBadge = pillText("", cAmber, cAmberSoft, Color.TRANSPARENT)
        card.addView(buildActionRow(
            iconRes = R.drawable.ic_battery,
            title = "Batería sin restricciones",
            subtitle = "Evita que Android cierre los gestos",
            badge = batteryBadge
        ) {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
            )
        })

        card.addView(divider())

        overlayBadge = pillText("", cAmber, cAmberSoft, Color.TRANSPARENT)
        card.addView(buildActionRow(
            iconRes = R.drawable.ic_layers,
            title = "Mostrar sobre otras apps",
            subtitle = "Necesario para abrir la cámara",
            badge = overlayBadge
        ) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        })

        if (Build.VERSION.SDK_INT >= 33) {
            card.addView(divider())
            val badge = pillText("", cAmber, cAmberSoft, Color.TRANSPARENT)
            notifBadge = badge
            card.addView(buildActionRow(
                iconRes = R.drawable.ic_bell,
                title = "Notificaciones",
                subtitle = "Requerido para servicio en segundo plano",
                badge = badge
            ) {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
                    } else {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        startActivity(intent)
                    }
                }
            })
        }

        return card
    }

    private fun refreshPermissionBadges() {
        val pm = getSystemService(PowerManager::class.java)
        val batteryOk = pm?.isIgnoringBatteryOptimizations(packageName) == true
        applyStatusBadge(batteryBadge, batteryOk)

        val overlayOk = Settings.canDrawOverlays(this)
        applyStatusBadge(overlayBadge, overlayOk)

        notifBadge?.let { badge ->
            val notifOk = if (Build.VERSION.SDK_INT >= 33) {
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            applyStatusBadge(badge, notifOk)
        }
    }

    private fun applyStatusBadge(badge: TextView, granted: Boolean) {
        badge.text = if (granted) "Listo" else "Activar"
        badge.setTextColor(if (granted) cGreen else cAmber)
        badge.background = roundedBox(
            fillColor = if (granted) cGreenSoft else cAmberSoft,
            strokeColor = Color.TRANSPARENT,
            radiusDp = 10
        )
    }

    private fun applyServiceState(enable: Boolean) {
        val intent = Intent(this, GestureService::class.java)
        if (enable) {
            startForegroundService(intent)
        } else {
            stopService(intent)
        }
    }

    private fun buildToggleRow(
        iconRes: Int,
        iconColor: Int,
        iconBg: Int,
        title: String,
        subtitle: String,
        checked: Boolean,
        onToggle: (Boolean) -> Unit
    ): View {
        val sw = styledSwitch(iconColor).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
            addView(iconContainer(iconRes, iconColor, iconBg, 38))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(10), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(context).apply {
                    text = title
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                })
                addView(TextView(context).apply {
                    text = subtitle
                    textSize = 12.5f
                    setTextColor(cMuted)
                })
            })
            addView(sw)
            setOnClickListener { sw.toggle() }
        }
    }

    private fun buildActionRow(
        iconRes: Int,
        title: String,
        subtitle: String,
        badge: TextView,
        onClick: () -> Unit
    ): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            addView(iconContainer(iconRes, cMuted, cSlatePill, 38))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(10), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(context).apply {
                    text = title
                    textSize = 14.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(cText)
                })
                addView(TextView(context).apply {
                    text = subtitle
                    textSize = 12f
                    setTextColor(cMuted)
                })
            })
            addView(badge)
            setOnClickListener { onClick() }
        }
    }

    private fun cardContainer(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBox(cCard, cBorder, 20)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
    }

    private fun iconContainer(iconRes: Int, tint: Int, bg: Int, sizeDp: Int): LinearLayout {
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = roundedBox(bg, Color.TRANSPARENT, (sizeDp * 0.34f).toInt())
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
            addView(ImageView(context).apply {
                setImageResource(iconRes)
                imageTintList = ColorStateList.valueOf(tint)
            }, LinearLayout.LayoutParams(dp(sizeDp / 2), dp(sizeDp / 2)))
        }
    }

    private fun pillText(textStr: String, textColor: Int, bg: Int, stroke: Int): TextView {
        return TextView(this).apply {
            text = textStr
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textColor)
            background = roundedBox(bg, stroke, 10)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
    }

    private fun styledSwitch(activeColor: Int): Switch {
        return Switch(this).apply {
            val states = arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf()
            )
            thumbTintList = ColorStateList(states, intArrayOf(cText, Color.parseColor("#CBD5E1")))
            trackTintList = ColorStateList(states, intArrayOf(activeColor, Color.parseColor("#334155")))
        }
    }

    private fun styledSeekBar(accentColor: Int): SeekBar {
        return SeekBar(this).apply {
            splitTrack = false
            val bgTrack = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(4).toFloat()
                setColor(Color.parseColor("#252F42"))
                setSize(0, dp(6))
            }
            val fillTrack = ClipDrawable(
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(4).toFloat()
                    setColor(accentColor)
                    setSize(0, dp(6))
                },
                Gravity.START,
                ClipDrawable.HORIZONTAL
            )
            val layers = LayerDrawable(arrayOf(bgTrack, fillTrack)).apply {
                setId(0, android.R.id.background)
                setId(1, android.R.id.progress)
                setLayerHeight(0, dp(6))
                setLayerHeight(1, dp(6))
                setLayerGravity(0, Gravity.CENTER_VERTICAL)
                setLayerGravity(1, Gravity.CENTER_VERTICAL)
            }
            progressDrawable = layers
            thumb = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setSize(dp(22), dp(22))
                setColor(accentColor)
                setStroke(dp(3), cCard)
            }
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
    }

    private fun roundedBox(fillColor: Int, strokeColor: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun divider(): View {
        return View(this).apply {
            setBackgroundColor(cDivider)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        }
    }

    private fun space(heightDp: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(heightDp))
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQ_NOTIF = 1
    }
}
