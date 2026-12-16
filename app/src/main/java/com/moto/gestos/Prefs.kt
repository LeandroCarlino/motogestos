package com.moto.gestos

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.roundToInt

/**
 * Centralizes user preferences and sensitivity threshold conversions.
 */
object Prefs {
    private const val FILE = "p"

    const val KEY_ON = "on"
    const val KEY_CAM = "cam"
    const val KEY_CHOP_THRESHOLD = "chop_threshold"
    const val KEY_TWIST_THRESHOLD = "twist_threshold"
    const val KEY_POCKET = "pocket"
    const val KEY_VIBRATE = "vibrate"

    const val CHOP_MIN = 15f
    const val CHOP_MAX = 40f
    const val CHOP_DEFAULT = 26f

    const val PRESET_FIRM = 32f
    const val PRESET_NORMAL = 26f
    const val PRESET_SOFT = 19f

    const val TWIST_MIN = 3.5f
    const val TWIST_MAX = 10.5f
    const val TWIST_DEFAULT = 6.5f

    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isEnabled(c: Context): Boolean = prefs(c).getBoolean(KEY_ON, false)
    fun setEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_ON, v).apply()

    fun isCameraEnabled(c: Context): Boolean = prefs(c).getBoolean(KEY_CAM, false)
    fun setCameraEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_CAM, v).apply()

    fun getChopThreshold(c: Context): Float =
        prefs(c).getFloat(KEY_CHOP_THRESHOLD, CHOP_DEFAULT).coerceIn(CHOP_MIN, CHOP_MAX)

    fun setChopThreshold(c: Context, v: Float) =
        prefs(c).edit().putFloat(KEY_CHOP_THRESHOLD, v.coerceIn(CHOP_MIN, CHOP_MAX)).apply()

    fun getTwistThreshold(c: Context): Float =
        prefs(c).getFloat(KEY_TWIST_THRESHOLD, TWIST_DEFAULT).coerceIn(TWIST_MIN, TWIST_MAX)

    fun setTwistThreshold(c: Context, v: Float) =
        prefs(c).edit().putFloat(KEY_TWIST_THRESHOLD, v.coerceIn(TWIST_MIN, TWIST_MAX)).apply()

    fun isPocketGuardEnabled(c: Context): Boolean = prefs(c).getBoolean(KEY_POCKET, false)
    fun setPocketGuardEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_POCKET, v).apply()

    fun isVibrateEnabled(c: Context): Boolean = prefs(c).getBoolean(KEY_VIBRATE, true)
    fun setVibrateEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_VIBRATE, v).apply()

    // Higher slider progress = higher sensitivity = lower required acceleration threshold.
    fun chopThresholdToProgress(t: Float): Int =
        (((CHOP_MAX - t.coerceIn(CHOP_MIN, CHOP_MAX)) / (CHOP_MAX - CHOP_MIN)) * 100f)
            .roundToInt().coerceIn(0, 100)

    fun progressToChopThreshold(p: Int): Float =
        CHOP_MAX - (p.coerceIn(0, 100) / 100f) * (CHOP_MAX - CHOP_MIN)

    fun twistThresholdToProgress(t: Float): Int =
        (((TWIST_MAX - t.coerceIn(TWIST_MIN, TWIST_MAX)) / (TWIST_MAX - TWIST_MIN)) * 100f)
            .roundToInt().coerceIn(0, 100)

    fun progressToTwistThreshold(p: Int): Float =
        TWIST_MAX - (p.coerceIn(0, 100) / 100f) * (TWIST_MAX - TWIST_MIN)

    fun chopLevelLabel(t: Float): String = when {
        t >= 33f -> "Muy firme"
        t >= 28f -> "Firme"
        t >= 23f -> "Normal"
        t >= 18f -> "Suave"
        else -> "Muy sensible"
    }

    fun twistLevelLabel(t: Float): String = when {
        t >= 8.5f -> "Firme"
        t >= 5.5f -> "Normal"
        else -> "Sensible"
    }
}
