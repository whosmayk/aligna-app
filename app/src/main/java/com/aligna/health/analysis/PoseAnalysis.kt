package com.aligna.health.analysis

/**
 * Fase 2 (pausada hasta tener físico).
 * En emulador se usará FakePoseProvider para no bloquear UI.
 * Reglas por ejercicio con thresholds configurables, sin magic numbers en UI.
 */
object AngleCalculator {
    fun angleDeg(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Double {
        val abx = ax - bx
        val aby = ay - by
        val cbx = cx - bx
        val cby = cy - by
        val dot = abx * cbx + aby * cby
        val magAb = kotlin.math.sqrt(abx * abx + aby * aby)
        val magCb = kotlin.math.sqrt(cbx * cbx + cby * cby)
        if (magAb == 0f || magCb == 0f) return 0.0
        val cos = (dot / (magAb * magCb)).coerceIn(-1f, 1f)
        return Math.toDegrees(kotlin.math.acos(cos).toDouble())
    }
}

data class RuleThresholds(
    val kneeMinDeg: Double = 80.0,
    val kneeMaxDeg: Double = 100.0,
    val torsoLeanMaxDeg: Double = 45.0
)
