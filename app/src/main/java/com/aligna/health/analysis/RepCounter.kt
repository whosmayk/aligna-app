package com.aligna.health.analysis

/**
 * Contador de repeticiones con histéresis sobre un progreso 0..1.
 * 0 = posición inicial (arriba/extendido), 1 = rango completo (abajo/flexión).
 * Cuenta una rep al volver a < [lowBand] tras superar [highBand].
 */
class RepCounter(
    private val highBand: Float = 0.8f,
    private val lowBand: Float = 0.2f
) {
    var count: Int = 0
        private set
    private var wasDown = false

    /** Devuelve el conteo actualizado. Ignora valores nulos (sin persona). */
    fun update(progress: Float?): Int {
        if (progress == null) return count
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

/** Progreso 0..1 del gesto principal por ejercicio, o null si no hay datos. */
fun repProgress(exerciseId: String, pose: Pose): Float? = when (exerciseId) {
    "squat", "assisted-squat", "lunge" ->
        pose.kneeAngle()?.let { ((170 - it) / (170 - 85)).toFloat().coerceIn(0f, 1f) }
    "pushup", "shoulder-press" ->
        pose.elbowAngle()?.let { ((165 - it) / (165 - 70)).toFloat().coerceIn(0f, 1f) }
    "romanian-deadlift" ->
        pose.hipAngle()?.let { ((175 - it) / (175 - 60)).toFloat().coerceIn(0f, 1f) }
    "glute-bridge" ->
        pose.hipAngle()?.let { ((it - 120) / (170 - 120)).toFloat().coerceIn(0f, 1f) }
    "heel-raises" -> null // Fase 2: requiere landmarks de pie (simulado en físico)
    else ->
        pose.kneeAngle()?.let { ((170 - it) / (170 - 85)).toFloat().coerceIn(0f, 1f) }
}
