package com.aligna.health.analysis

import kotlin.math.PI
import kotlin.math.sin

/**
 * Proveedor sintético de poses para EMULADOR (sin cámara real ni persona).
 * Simula una sentadilla frontal cíclica (~4 s por rep) y expone el progreso
 * sintético para el contador. En físico no se usa.
 */
object FakePoseProvider {
    /** Progreso 0..1 del ciclo actual según el tiempo. */
    fun progress(nowMs: Long, periodMs: Long = 4000): Float {
        val phase = ((nowMs % periodMs).toFloat() / periodMs) * 2 * PI
        return ((1 - kotlin.math.cos(phase)) / 2).toFloat() // 0→1→0 suave
    }

    fun pose(nowMs: Long): Pose {
        val b = progress(nowMs).toDouble()
        fun p(x: Double, y: Double, v: Float = 1f) = PosePoint(x.toFloat(), y.toFloat(), v)
        val pts = MutableList(33) { p(0.0, 0.0, 0f) }
        val hipY = 0.45 + 0.12 * b
        val shY = 0.25 + 0.10 * b
        pts[Joints.NOSE] = p(0.5, shY - 0.12)
        pts[Joints.L_SHOULDER] = p(0.42, shY)
        pts[Joints.R_SHOULDER] = p(0.58, shY)
        pts[Joints.L_ELBOW] = p(0.38, shY + 0.12)
        pts[Joints.R_ELBOW] = p(0.62, shY + 0.12)
        pts[Joints.L_WRIST] = p(0.36, shY + 0.24)
        pts[Joints.R_WRIST] = p(0.64, shY + 0.24)
        pts[Joints.L_HIP] = p(0.44, hipY)
        pts[Joints.R_HIP] = p(0.56, hipY)
        pts[Joints.L_KNEE] = p(0.44 + 0.05 * b, 0.70)
        pts[Joints.R_KNEE] = p(0.56 - 0.05 * b, 0.70)
        pts[Joints.L_ANKLE] = p(0.44 + 0.03 * b, 0.92)
        pts[Joints.R_ANKLE] = p(0.56 - 0.03 * b, 0.92)
        return pts
    }
}

fun isEmulator(): Boolean {
    val f = android.os.Build.FINGERPRINT.lowercase()
    if (f.contains("generic") || f.contains("emulator") || f.contains("sdk_google") ||
        f.startsWith("google/sdk") || f.contains("vbox")
    ) return true
    val h = android.os.Build.HARDWARE.lowercase()
    if (h.contains("ranchu") || h.contains("goldfish") || h.contains("vbox")) return true
    val m = android.os.Build.MODEL.lowercase()
    if (m.contains("emulator") || m == "sdk" || m.contains("sdk_")) return true
    val p = android.os.Build.PRODUCT.lowercase()
    if (p.contains("sdk") || p.contains("emulator") || p.contains("vbox") ||
        p.contains("ranchu") || p.contains("goldfish")
    ) return true
    return false
}
