package com.aligna.health.analysis

/** Landmark de imagen y, cuando existe, su posición 3D estimada en metros. */
data class PosePoint(
    val x: Float,
    val y: Float,
    val visibility: Float = 1f,
    val z: Float = 0f,
    val worldX: Float? = null,
    val worldY: Float? = null,
    val worldZ: Float? = null
)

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
    const val L_HEEL = 29
    const val R_HEEL = 30
    const val L_FOOT_INDEX = 31
    const val R_FOOT_INDEX = 32
}

/** Conexiones para dibujar el esqueleto. */
val POSE_CONNECTIONS = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 7, 0 to 4, 4 to 5, 5 to 6, 6 to 8,
    9 to 10, 11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16,
    11 to 23, 12 to 24, 23 to 24,
    23 to 25, 25 to 27, 24 to 26, 26 to 28
)

typealias Pose = List<PosePoint>

private data class Vector3(val x: Double, val y: Double, val z: Double) {
    operator fun minus(other: Vector3) = Vector3(x - other.x, y - other.y, z - other.z)
    fun dot(other: Vector3) = x * other.x + y * other.y + z * other.z
    fun length() = kotlin.math.sqrt(dot(this))
    fun unit(): Vector3? = length().takeIf { it > 1e-6 }?.let { Vector3(x / it, y / it, z / it) }
}

private fun PosePoint.vector() = Vector3(
    (worldX ?: x).toDouble(),
    (worldY ?: y).toDouble(),
    (worldZ ?: z).toDouble()
)

private fun Pose.lateralAxis(): Vector3? {
    val left = getOrNull(Joints.L_SHOULDER)?.vector() ?: return null
    val right = getOrNull(Joints.R_SHOULDER)?.vector() ?: return null
    return (right - left).unit()
}

private fun Pose.outwardRatio(startIndex: Int, endIndex: Int, side: Int): Double? {
    val axis = lateralAxis() ?: return null
    val start = getOrNull(startIndex)?.vector() ?: return null
    val end = getOrNull(endIndex)?.vector() ?: return null
    val movement = end - start
    val length = movement.length().takeIf { it > 1e-6 } ?: return null
    val outwardSign = if (side == Joints.L_HIP || side == Joints.L_ELBOW) -1.0 else 1.0
    return movement.dot(axis) * outwardSign / length
}

fun Pose.isVisible(vararg idx: Int, min: Float = 0.5f): Boolean =
    idx.all { it in indices && this[it].visibility >= min }

private fun Pose.angle(a: Int, b: Int, c: Int): Double {
    val A = this[a]; val B = this[b]; val C = this[c]
    if (A.worldX != null && A.worldY != null && A.worldZ != null &&
        B.worldX != null && B.worldY != null && B.worldZ != null &&
        C.worldX != null && C.worldY != null && C.worldZ != null
    ) {
        return AngleCalculator.angleDeg3d(
            A.worldX, A.worldY, A.worldZ,
            B.worldX, B.worldY, B.worldZ,
            C.worldX, C.worldY, C.worldZ
        )
    }
    return AngleCalculator.angleDeg3d(A.x, A.y, A.z, B.x, B.y, B.z, C.x, C.y, C.z)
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

fun Pose.kneeAngle(side: Int): Double? {
    val (hip, knee, ankle) = if (side == Joints.L_KNEE) {
        Triple(Joints.L_HIP, Joints.L_KNEE, Joints.L_ANKLE)
    } else {
        Triple(Joints.R_HIP, Joints.R_KNEE, Joints.R_ANKLE)
    }
    return if (isVisible(hip, knee, ankle)) angle(hip, knee, ankle) else null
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

fun Pose.elbowAngle(side: Int): Double? {
    val (shoulder, elbow, wrist) = if (side == Joints.L_ELBOW) {
        Triple(Joints.L_SHOULDER, Joints.L_ELBOW, Joints.L_WRIST)
    } else {
        Triple(Joints.R_SHOULDER, Joints.R_ELBOW, Joints.R_WRIST)
    }
    return if (isVisible(shoulder, elbow, wrist)) angle(shoulder, elbow, wrist) else null
}

fun Pose.ankleAngle(side: Int): Double? {
    val (knee, ankle, foot) = if (side == Joints.L_ANKLE) {
        Triple(Joints.L_KNEE, Joints.L_ANKLE, Joints.L_FOOT_INDEX)
    } else {
        Triple(Joints.R_KNEE, Joints.R_ANKLE, Joints.R_FOOT_INDEX)
    }
    return if (isVisible(knee, ankle, foot)) angle(knee, ankle, foot) else null
}

/** Elevación lateral de la pierna relativa al eje hombro-cadera. */
fun Pose.hipAbductionProgress(side: Int): Float? {
    val (hip, knee) = if (side == Joints.L_HIP) Joints.L_HIP to Joints.L_KNEE else Joints.R_HIP to Joints.R_KNEE
    if (!isVisible(hip, knee, Joints.L_SHOULDER, Joints.R_SHOULDER)) return null
    return outwardRatio(hip, knee, side)?.let { ((it - 0.12) / 0.55).toFloat().coerceIn(0f, 1f) }
}

/** Rotación externa estimada por el desplazamiento lateral del antebrazo con el codo fijo. */
fun Pose.shoulderRotationProgress(side: Int): Float? {
    val (shoulder, elbow, wrist, hip) = if (side == Joints.L_ELBOW) {
        listOf(Joints.L_SHOULDER, Joints.L_ELBOW, Joints.L_WRIST, Joints.L_HIP)
    } else {
        listOf(Joints.R_SHOULDER, Joints.R_ELBOW, Joints.R_WRIST, Joints.R_HIP)
    }
    if (!isVisible(shoulder, elbow, wrist, hip, Joints.L_SHOULDER, Joints.R_SHOULDER)) return null
    val flex = elbowAngle(side) ?: return null
    if (flex !in 55.0..125.0) return null
    val axis = lateralAxis() ?: return null
    val leftHip = getOrNull(Joints.L_HIP)?.vector() ?: return null
    val rightHip = getOrNull(Joints.R_HIP)?.vector() ?: return null
    val hipWidth = (rightHip - leftHip).length().takeIf { it > 1e-6 } ?: return null
    val elbowPoint = this[elbow].vector()
    val hipPoint = this[hip].vector()
    if (kotlin.math.abs((elbowPoint - hipPoint).dot(axis)) > hipWidth * 0.75) return null
    return outwardRatio(elbow, wrist, elbow)?.let { ((it + 0.1) / 0.45).toFloat().coerceIn(0f, 1f) }
}

/** Inclinación del torso respecto a la vertical (grados). 0 = vertical. */
fun Pose.torsoLean(): Double? {
    val ls = getOrNull(Joints.L_SHOULDER) ?: return null
    val rs = getOrNull(Joints.R_SHOULDER) ?: return null
    val lh = getOrNull(Joints.L_HIP) ?: return null
    val rh = getOrNull(Joints.R_HIP) ?: return null
    if (!isVisible(Joints.L_SHOULDER, Joints.R_SHOULDER, Joints.L_HIP, Joints.R_HIP)) return null
    val hasWorld = listOf(ls, rs, lh, rh).all {
        it.worldX != null && it.worldY != null && it.worldZ != null
    }
    val midShX = if (hasWorld) (ls.worldX!! + rs.worldX!!) / 2 else (ls.x + rs.x) / 2
    val midHipX = if (hasWorld) (lh.worldX!! + rh.worldX!!) / 2 else (lh.x + rh.x) / 2
    val midShY = if (hasWorld) (ls.worldY!! + rs.worldY!!) / 2 else (ls.y + rs.y) / 2
    val midHipY = if (hasWorld) (lh.worldY!! + rh.worldY!!) / 2 else (lh.y + rh.y) / 2
    val dx = (midShX - midHipX).toDouble()
    // El eje vertical de los world landmarks puede tener cualquiera de los dos signos;
    // el ángulo con la vertical depende de la magnitud, no de esa convención.
    val vertical = kotlin.math.abs((midShY - midHipY).toDouble())
    val midShZ = if (hasWorld) (ls.worldZ!! + rs.worldZ!!) / 2 else (ls.z + rs.z) / 2
    val midHipZ = if (hasWorld) (lh.worldZ!! + rh.worldZ!!) / 2 else (lh.z + rh.z) / 2
    val dz = (midShZ - midHipZ).toDouble()
    val horizontal = kotlin.math.sqrt(dx * dx + dz * dz)
    if (vertical < 1e-6) return 90.0
    return Math.toDegrees(kotlin.math.atan2(horizontal, vertical))
}

/** Elevación del brazo: 0° junto al cuerpo, ~90° horizontal, ~180° arriba. */
fun Pose.shoulderElevation(): Double? {
    val left = if (isVisible(Joints.L_HIP, Joints.L_SHOULDER, Joints.L_WRIST)) {
        angle(Joints.L_HIP, Joints.L_SHOULDER, Joints.L_WRIST)
    } else null
    val right = if (isVisible(Joints.R_HIP, Joints.R_SHOULDER, Joints.R_WRIST)) {
        angle(Joints.R_HIP, Joints.R_SHOULDER, Joints.R_WRIST)
    } else null
    if (left == null && right == null) return null
    return listOfNotNull(left, right).maxOrNull()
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
