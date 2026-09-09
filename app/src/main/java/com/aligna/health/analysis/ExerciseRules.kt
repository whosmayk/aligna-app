package com.aligna.health.analysis

/**
 * Motor de reglas por ejercicio. Umbrales configurables aquí (data), nunca en UI.
 * Cada regla devuelve un aviso si se incumple; el estado global es el peor caso.
 */
enum class FeedbackStatus { OK, WARN, BAD }

data class RuleIssue(val code: String, val messageEs: String, val status: FeedbackStatus)

data class Evaluation(val status: FeedbackStatus, val issues: List<RuleIssue>) {
    companion object {
        fun ok() = Evaluation(FeedbackStatus.OK, emptyList())
        fun noPerson() = Evaluation(
            FeedbackStatus.WARN,
            listOf(RuleIssue("NO_PERSON", "Colócate frente a la cámara con el cuerpo completo visible", FeedbackStatus.WARN))
        )
    }
}

data class Thresholds(
    val kneeMin: Double = 80.0,      // sentadilla profunda objetivo
    val kneeMax: Double = 170.0,     // extensión casi completa
    val torsoLeanMax: Double = 45.0, // inclinación máxima torso
    val valgusMax: Double = 0.35,    // valgo tolerable
    val elbowMin: Double = 70.0,     // flexión objetivo (flexiones/press)
    val elbowMax: Double = 165.0,
    val hipMin: Double = 60.0,       // bisagra mínima (peso muerto/remo)
    val hipMax: Double = 175.0
)

private val DEFAULTS = Thresholds()

/** Umbrales por ejercicio (sobrescriben el default). */
val EXERCISE_THRESHOLDS: Map<String, Thresholds> = mapOf(
    "squat" to Thresholds(kneeMin = 85.0, torsoLeanMax = 45.0),
    "assisted-squat" to Thresholds(kneeMin = 90.0, torsoLeanMax = 50.0),
    "lunge" to Thresholds(kneeMin = 85.0, torsoLeanMax = 30.0),
    "pushup" to Thresholds(elbowMin = 70.0, elbowMax = 165.0),
    "shoulder-press" to Thresholds(torsoLeanMax = 15.0),
    "plank" to Thresholds(),
    "romanian-deadlift" to Thresholds(hipMin = 60.0, hipMax = 175.0, torsoLeanMax = 90.0),
    "shoulder-flexion" to Thresholds(torsoLeanMax = 15.0),
    "glute-bridge" to Thresholds()
)

fun evaluatePose(exerciseId: String, pose: Pose?): Evaluation {
    if (pose == null || pose.size < 33) return Evaluation.noPerson()
    val t = EXERCISE_THRESHOLDS[exerciseId] ?: DEFAULTS
    val issues = mutableListOf<RuleIssue>()
    when (exerciseId) {
        "squat", "assisted-squat", "lunge" -> {
            pose.kneeAngle()?.let { knee ->
                if (knee < t.kneeMin - 15) issues += RuleIssue("KNEE_DEEP", "Baja un poco más (rodilla ${knee.toInt()}°)", FeedbackStatus.WARN)
            }
            pose.torsoLean()?.let { lean ->
                if (lean > t.torsoLeanMax) issues += RuleIssue("TORSO_LEAN", "Endereza el torso (${lean.toInt()}°)", FeedbackStatus.BAD)
            }
            pose.kneeValgus(Joints.L_KNEE)?.let { v ->
                if (v > t.valgusMax) issues += RuleIssue("KNEE_VALGUS", "Rodillas hacia fuera, siguen al pie", FeedbackStatus.BAD)
            }
        }
        "pushup" -> {
            pose.elbowAngle()?.let { el ->
                if (el > t.elbowMax && pose.torsoLean() != null) {
                    // arriba del todo: ok, sin aviso
                }
            }
            pose.hipAngle()?.let { hip ->
                if (hip < 150) issues += RuleIssue("HIP_SAG", "Cadera alineada, no la hundas", FeedbackStatus.BAD)
            }
        }
        "shoulder-press", "shoulder-flexion", "shoulder-rotation" -> {
            pose.torsoLean()?.let { lean ->
                if (lean > t.torsoLeanMax) issues += RuleIssue("LEAN_BACK", "No te inclines atrás (${lean.toInt()}°)", FeedbackStatus.WARN)
            }
        }
        "romanian-deadlift", "bent-over-row" -> {
            pose.hipAngle()?.let { hip ->
                if (hip > t.hipMax) issues += RuleIssue("NO_HINGE", "Bisagra la cadera hacia atrás", FeedbackStatus.WARN)
                if (hip < t.hipMin) issues += RuleIssue("TOO_LOW", "No bajes de más, espalda neutra", FeedbackStatus.WARN)
            }
        }
        "plank" -> {
            pose.hipAngle()?.let { hip ->
                if (hip < 150) issues += RuleIssue("HIP_SAG", "Sube la cadera, cuerpo recto", FeedbackStatus.BAD)
                if (hip > 175) issues += RuleIssue("HIP_PIKE", "Baja un poco la cadera", FeedbackStatus.WARN)
            }
        }
        "glute-bridge" -> {
            pose.hipAngle()?.let { hip ->
                if (hip < 140) issues += RuleIssue("LOW_BRIDGE", "Sube más la cadera", FeedbackStatus.WARN)
            }
        }
        else -> {
            if (!pose.isVisible(Joints.L_SHOULDER, Joints.R_SHOULDER, Joints.L_HIP, Joints.R_HIP)) {
                return Evaluation.noPerson()
            }
        }
    }
    val worst = issues.maxByOrNull { it.status.ordinal }?.status ?: FeedbackStatus.OK
    return Evaluation(worst, issues)
}
