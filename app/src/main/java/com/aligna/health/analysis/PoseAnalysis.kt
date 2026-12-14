package com.aligna.health.analysis

/**
 * Geometría de pose independiente de la UI para poder evaluar landmarks reales y sintéticos.
 */
object AngleCalculator {
    fun angleDeg(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Double {
        return angleDeg3d(ax, ay, 0f, bx, by, 0f, cx, cy, 0f)
    }

    fun angleDeg3d(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ): Double {
        val abx = ax - bx
        val aby = ay - by
        val abz = az - bz
        val cbx = cx - bx
        val cby = cy - by
        val cbz = cz - bz
        val dot = abx * cbx + aby * cby + abz * cbz
        val magAb = kotlin.math.sqrt(abx * abx + aby * aby + abz * abz)
        val magCb = kotlin.math.sqrt(cbx * cbx + cby * cby + cbz * cbz)
        if (magAb == 0f || magCb == 0f) return 0.0
        val cos = (dot / (magAb * magCb)).coerceIn(-1f, 1f)
        return Math.toDegrees(kotlin.math.acos(cos).toDouble())
    }
}
