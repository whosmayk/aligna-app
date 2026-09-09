package com.aligna.health.analysis

import com.aligna.health.analysis.AngleCalculator.angleDeg

/** Punto 2D normalizado (0..1) con visibilidad. Independiente de MediaPipe para testear sin SDK. */
data class PosePoint(val x: Float, val y: Float, val visibility: Float = 1f)

/** Índices BlazePose-33 usados por MediaPipe Pose Landmarker. */
object Joints {
    const val NOSE = 0
    const val L_SHOULDER = 11
    const val R_SHOULDER = 12
    const val L_ELBOW = 13
    const val R_ELBOW = 14
    const val L_WRIST = 15
    const val R_WRIST = 16
    const val L_HIP = 23
    const val R_HIP = 24
    const val L_KNEE = 25
    const val R_KNEE = 26
    const val L_ANKLE = 27
    const val R_ANKLE = 28
}

/** Conexiones para dibujar el esqueleto. */
val POSE_CONNECTIONS = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 7, 0 to 4, 4 to 5, 5 to 6, 6 to 8,
    9 to 10, 11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16,
    11 to 23, 12 to 24, 23 to 24,
    23 to 25, 25 to 27, 24 to 26, 26 to 28
)

typealias Pose = List<PosePoint>

fun Pose.isVisible(vararg idx: Int, min: Float = 0.5f): Boolean =
    idx.all { it in indices && this[it].visibility >= min }

private fun Pose.angle(a: Int, b: Int, c: Int): Double {
    val A = this[a]; val B = this[b]; val C = this[c]
    return angleDeg(A.x, A.y, B.x, B.y, C.x, C.y)
}

/** Ángulo de rodilla (promedio ambas). 180 = extendida, ~90 = sentadilla profunda. */
fun Pose.kneeAngle(): Double? {
    if (!isVisible(Joints.L_HIP, Joints.L_KNEE, Joints.L_ANKLE) &&
        !isVisible(Joints.R_HIP, Joints.R_KNEE, Joints.R_ANKLE)
    ) return null
    val l = if (isVisible(Joints.L_HIP, Joints.L_KNEE, Joints.L_ANKLE)) angle(Joints.L_HIP, Joints.L_KNEE, Joints.L_ANKLE) else null
    val r = if (isVisible(Joints.R_HIP, Joints.R_KNEE, Joints.R_ANKLE)) angle(Joints.R_HIP, Joints.R_KNEE, Joints.R_ANKLE) else null
    return averageOf(l, r)
}

/** Ángulo de cadera (tronco-muslo). 180 = de pie recto. */
fun Pose.hipAngle(): Double? {
    val l = if (isVisible(Joints.L_SHOULDER, Joints.L_HIP, Joints.L_KNEE)) angle(Joints.L_SHOULDER, Joints.L_HIP, Joints.L_KNEE) else null
    val r = if (isVisible(Joints.R_SHOULDER, Joints.R_HIP, Joints.R_KNEE)) angle(Joints.R_SHOULDER, Joints.R_HIP, Joints.R_KNEE) else null
    if (l == null && r == null) return null
    return averageOf(l, r)
}

/** Ángulo de codo (promedio). */
fun Pose.elbowAngle(): Double? {
    val l = if (isVisible(Joints.L_SHOULDER, Joints.L_ELBOW, Joints.L_WRIST)) angle(Joints.L_SHOULDER, Joints.L_ELBOW, Joints.L_WRIST) else null
    val r = if (isVisible(Joints.R_SHOULDER, Joints.R_ELBOW, Joints.R_WRIST)) angle(Joints.R_SHOULDER, Joints.R_ELBOW, Joints.R_WRIST) else null
    if (l == null && r == null) return null
    return averageOf(l, r)
}

/** Inclinación del torso respecto a la vertical (grados). 0 = vertical. */
fun Pose.torsoLean(): Double? {
    val ls = getOrNull(Joints.L_SHOULDER) ?: return null
    val rs = getOrNull(Joints.R_SHOULDER) ?: return null
    val lh = getOrNull(Joints.L_HIP) ?: return null
    val rh = getOrNull(Joints.R_HIP) ?: return null
    if (!isVisible(Joints.L_SHOULDER, Joints.R_SHOULDER, Joints.L_HIP, Joints.R_HIP)) return null
    val midShX = (ls.x + rs.x) / 2
    val midShY = (ls.y + rs.y) / 2
    val midHipX = (lh.x + rh.x) / 2
    val midHipY = (lh.y + rh.y) / 2
    val dx = (midShX - midHipX).toDouble()
    val dy = (midHipY - midShY).toDouble() // y crece hacia abajo: tronco arriba => dy > 0
    if (dy <= 0) return 90.0
    return Math.toDegrees(kotlin.math.atan2(kotlin.math.abs(dx), dy).toDouble())
}

/** Valgo de rodilla: desplazamiento lateral de rodilla vs línea cadera-tobillo (0..1, aprox). */
fun Pose.kneeValgus(side: Int = Joints.L_KNEE): Double? {
    val hip = if (side == Joints.L_KNEE) Joints.L_HIP else Joints.R_HIP
    val ankle = if (side == Joints.L_KNEE) Joints.L_ANKLE else Joints.R_ANKLE
    if (!isVisible(hip, side, ankle)) return null
    val h = this[hip]; val k = this[side]; val a = this[ankle]
    val denom = (a.y - h.y).takeIf { it != 0f } ?: return null
    val expectedX = h.x + (a.x - h.x) * ((k.y - h.y) / denom)
    // Normaliza por el ancho de cadera (estable) en vez del ancho de pierna.
    val lh = getOrNull(Joints.L_HIP) ?: return null
    val rh = getOrNull(Joints.R_HIP) ?: return null
    val hipWidth = kotlin.math.abs(rh.x - lh.x).coerceAtLeast(0.05f)
    return (kotlin.math.abs(k.x - expectedX).toDouble() / hipWidth)
}

private fun averageOf(a: Double?, b: Double?): Double = when {
    a != null && b != null -> (a + b) / 2
    a != null -> a
    b != null -> b
    else -> 0.0
}
