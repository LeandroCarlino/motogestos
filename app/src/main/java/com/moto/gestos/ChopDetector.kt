package com.moto.gestos

import kotlin.math.sqrt

/**
 * Shared double-chop accelerometer detector with cold-start gravity initialization
 * and hysteresis drop gating to prevent false triggers from a single bump or pocket motion.
 */
class ChopDetector {
    data class Result(val magnitude: Float, val spikeDetected: Boolean, val triggered: Boolean)

    private val g = FloatArray(3)
    private var gInit = false
    private var spikes = 0
    private var lastSpike = 0L
    private var waitingForDrop = false
    private var lastTrigger = 0L

    fun reset() {
        gInit = false
        spikes = 0
        lastSpike = 0L
        waitingForDrop = false
        lastTrigger = 0L
    }

    fun process(values: FloatArray, now: Long, threshold: Float): Result {
        if (!gInit) {
            g[0] = values[0]
            g[1] = values[1]
            g[2] = values[2]
            gInit = true
            return Result(0f, spikeDetected = false, triggered = false)
        }

        for (k in 0..2) {
            g[k] = 0.85f * g[k] + 0.15f * values[k]
        }

        val x = values[0] - g[0]
        val y = values[1] - g[1]
        val z = values[2] - g[2]
        val mag = sqrt(x * x + y * y + z * z)

        if (now - lastTrigger < 1400L) {
            return Result(mag, spikeDetected = false, triggered = false)
        }

        if (waitingForDrop && (mag < threshold * 0.55f || now - lastSpike > 280L)) {
            waitingForDrop = false
        }

        if (spikes > 0 && now - lastSpike > 700L) {
            spikes = 0
        }

        if (!waitingForDrop && mag >= threshold && now - lastSpike >= 140L) {
            waitingForDrop = true
            return if (spikes == 1) {
                spikes = 0
                lastTrigger = now
                lastSpike = now
                Result(mag, spikeDetected = true, triggered = true)
            } else {
                spikes = 1
                lastSpike = now
                Result(mag, spikeDetected = true, triggered = false)
            }
        }

        return Result(mag, spikeDetected = false, triggered = false)
    }
}
