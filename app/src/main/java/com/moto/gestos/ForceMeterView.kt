package com.moto.gestos

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.View

/**
 * Real-time accelerometer force bar with peak hold and a movable threshold cutoff marker.
 */
class ForceMeterView(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private val maxScale = 45f

    var threshold: Float = Prefs.CHOP_DEFAULT
        set(value) {
            field = value.coerceIn(Prefs.CHOP_MIN, Prefs.CHOP_MAX)
            invalidate()
        }

    var peakForce: Float = 0f
        private set

    private var currentForce: Float = 0f
    private var peakTimestamp: Long = 0L
    private var triggeredUntil: Long = 0L

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A2232")
        style = Paint.Style.FILL
    }
    private val trackStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A3548")
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val peakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        style = Paint.Style.FILL
    }
    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8FAFC")
        style = Paint.Style.FILL
    }

    private val rect = RectF()
    private val barRect = RectF()
    private val trianglePath = Path()

    fun updateSample(magnitude: Float, triggered: Boolean) {
        val now = SystemClock.elapsedRealtime()
        currentForce = if (magnitude > currentForce) {
            magnitude
        } else {
            currentForce * 0.80f + magnitude * 0.20f
        }

        if (magnitude >= peakForce || now - peakTimestamp > 1800L) {
            peakForce = if (magnitude >= peakForce) magnitude else maxOf(magnitude, peakForce * 0.92f)
            peakTimestamp = now
        }

        if (triggered) {
            triggeredUntil = now + 1100L
        }
        invalidate()
    }

    fun resetMeter() {
        currentForce = 0f
        peakForce = 0f
        peakTimestamp = 0L
        triggeredUntil = 0L
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val now = SystemClock.elapsedRealtime()
        val topOffset = 5f * d
        val barHeight = (h - topOffset - 2f * d).coerceAtLeast(10f * d)
        val radius = barHeight / 2f

        rect.set(0f, topOffset, w, topOffset + barHeight)
        canvas.drawRoundRect(rect, radius, radius, trackPaint)
        canvas.drawRoundRect(rect, radius, radius, trackStrokePaint)

        val fillRatio = (currentForce / maxScale).coerceIn(0f, 1f)
        if (fillRatio > 0.01f) {
            val fillWidth = (w * fillRatio).coerceAtLeast(barHeight.coerceAtMost(w * fillRatio * 2f))
            barPaint.color = when {
                now < triggeredUntil -> Color.parseColor("#22C55E")
                currentForce >= threshold -> Color.parseColor("#FFB300")
                else -> Color.parseColor("#38BDF8")
            }
            barRect.set(0f, topOffset, fillWidth.coerceAtMost(w), topOffset + barHeight)
            canvas.drawRoundRect(barRect, radius, radius, barPaint)
        }

        // Peak hold marker
        val peakRatio = (peakForce / maxScale).coerceIn(0f, 1f)
        if (peakRatio > 0.03f) {
            val px = (w * peakRatio).coerceIn(2f * d, w - 2f * d)
            canvas.drawRoundRect(
                px - 1.5f * d,
                topOffset + 2f * d,
                px + 1.5f * d,
                topOffset + barHeight - 2f * d,
                1.5f * d,
                1.5f * d,
                peakPaint
            )
        }

        // Movable threshold cutoff line + top pointer triangle
        val threshX = (w * (threshold / maxScale)).coerceIn(4f * d, w - 4f * d)
        canvas.drawRoundRect(
            threshX - 1.5f * d,
            topOffset - 1f * d,
            threshX + 1.5f * d,
            topOffset + barHeight + 1f * d,
            1.5f * d,
            1.5f * d,
            markerPaint
        )

        trianglePath.reset()
        trianglePath.moveTo(threshX - 4f * d, 0f)
        trianglePath.lineTo(threshX + 4f * d, 0f)
        trianglePath.lineTo(threshX, topOffset)
        trianglePath.close()
        canvas.drawPath(trianglePath, markerPaint)
    }
}
