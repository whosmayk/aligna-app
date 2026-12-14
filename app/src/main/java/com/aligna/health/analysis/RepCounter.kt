package com.aligna.health.analysis

/**
 * Contador de repeticiones con histéresis sobre un progreso 0..1.
 * 0 = posición inicial (arriba/extendido), 1 = rango completo (abajo/flexión).
 * Cuenta una rep al volver a < [lowBand] tras superar [highBand].
 */
class RepCounter(
    private val highBand: Float = 0.7f,
    private val lowBand: Float = 0.3f
) {
    var count: Int = 0
        private set
    private var wasDown = false

    /** Los datos nulos desarman el ciclo parcial para no contar tras perder la pose. */
    fun update(progress: Float?): Int {
        if (progress == null) {
            wasDown = false
            return count
        }
        if (!wasDown && progress >= highBand) wasDown = true
        if (wasDown && progress <= lowBand) {
            wasDown = false
            count++
        }
        return count
    }

    fun reset() {
        count = 0
        wasDown = false
    }
}

fun supportsAutomaticRepCount(exerciseId: String): Boolean = exerciseId in setOf(
    "squat", "assisted-squat", "lunge", "pushup", "shoulder-press", "shoulder-flexion",
    "shoulder-rotation", "romanian-deadlift", "bent-over-row", "glute-bridge",
    "seated-knee-extension", "hip-abduction", "heel-raises"
)

fun usesPerSideRepCounter(exerciseId: String): Boolean = exerciseId in setOf(
    "shoulder-rotation", "seated-knee-extension", "hip-abduction"
)

fun repProgressForSide(exerciseId: String, pose: Pose, side: Int): Float? = when (exerciseId) {
    "shoulder-rotation" -> pose.shoulderRotationProgress(side)
    "seated-knee-extension" -> pose.kneeAngle(side)?.let {
        ((170.0 - it) / 85.0).toFloat().coerceIn(0f, 1f)
    }
    "hip-abduction" -> pose.hipAbductionProgress(side)
    else -> null
}

private fun Pose.minimumElbowAngle(): Double? =
    listOfNotNull(elbowAngle(Joints.L_ELBOW), elbowAngle(Joints.R_ELBOW)).minOrNull()

/** Progreso 0..1 del gesto principal por ejercicio. Null significa que no hay una métrica fiable. */
fun repProgress(exerciseId: String, pose: Pose): Float? = when (exerciseId) {
    "squat", "assisted-squat" ->
        pose.kneeAngle()?.let { ((170.0 - it) / 85.0).toFloat().coerceIn(0f, 1f) }
    "lunge" -> {
        val left = pose.kneeAngle(Joints.L_KNEE)
        val right = pose.kneeAngle(Joints.R_KNEE)
        listOfNotNull(left, right).minOrNull()?.let {
            ((170.0 - it) / 85.0).toFloat().coerceIn(0f, 1f)
        }
    }
    "pushup" -> {
        pose.torsoLean()?.takeIf { it >= 35.0 }?.let {
            pose.minimumElbowAngle()?.let { ((165.0 - it) / 95.0).toFloat().coerceIn(0f, 1f) }
        }
    }
    "bent-over-row" -> {
        pose.hipAngle()?.takeIf { it in 70.0..165.0 }?.let {
            pose.minimumElbowAngle()?.let { elbow ->
                ((165.0 - elbow) / 95.0).toFloat().coerceIn(0f, 1f)
            }
        }
    }
    "shoulder-press" ->
        pose.shoulderElevation()?.let { ((it - 20.0) / 145.0).toFloat().coerceIn(0f, 1f) }
    "shoulder-flexion" ->
        pose.shoulderElevation()?.let { ((it - 15.0) / 90.0).toFloat().coerceIn(0f, 1f) }
    "romanian-deadlift" -> pose.hipAngle()?.let { hip ->
        if (hip !in 65.0..165.0) 0f else ((175.0 - hip) / 85.0).toFloat().coerceIn(0f, 1f)
    }
    "glute-bridge" ->
        pose.hipAngle()?.let { ((it - 90.0) / 80.0).toFloat().coerceIn(0f, 1f) }
    "heel-raises" -> listOfNotNull(
        pose.ankleAngle(Joints.L_ANKLE), pose.ankleAngle(Joints.R_ANKLE)
    ).maxOrNull()?.let { ((it - 95.0) / 50.0).toFloat().coerceIn(0f, 1f) }
    // La plancha es estática; los movimientos por lado se cuentan con repProgressForSide.
    "plank", "hip-abduction", "shoulder-rotation", "seated-knee-extension" -> null
    else -> null
}
