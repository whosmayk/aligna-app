package com.aligna.health.analysis

/**
 * Decide cuándo bajar a un modelo más ligero. Recibe una muestra de FPS por segundo
 * (ver [PoseLandmarkerHelper.fps]); tras [warmupSamples] muestras de calentamiento, si hay
 * [lowSamplesNeeded] muestras seguidas por debajo de [minFps] propone `quality.lighter()`.
 * FPS 0 = sin frames (cámara pausada / sin persona): no cuenta.
 */
class AdaptiveQualityController(
    initial: PoseQuality,
    private val minFps: Int = 12,
    private val lowSamplesNeeded: Int = 5,
    private val warmupSamples: Int = 3
) {
    var current: PoseQuality = initial
        private set
    private var seen = 0
    private var low = 0

    /** Devuelve la nueva calidad si hay que bajar; null si se mantiene. */
    fun onFpsSample(fps: Int): PoseQuality? {
        if (fps <= 0) return null
        if (++seen <= warmupSamples) return null
        low = if (fps < minFps) low + 1 else 0
        if (low < lowSamplesNeeded) return null
        val next = current.lighter() ?: return null
        reset(next)
        return next
    }

    fun reset(q: PoseQuality) { current = q; seen = 0; low = 0 }
}
