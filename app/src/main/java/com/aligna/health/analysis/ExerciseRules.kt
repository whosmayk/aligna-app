package com.aligna.health.analysis

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aligna.health.R

/**
 * Motor de reglas por ejercicio. Umbrales configurables aquí (data), nunca en UI.
 * Textos por resource ID (ES/EN/PT) — el idioma lo resuelve el sistema.
 */
enum class FeedbackStatus { OK, WARN, BAD }

data class RuleIssue(
    val code: String,
    val status: FeedbackStatus,
    @StringRes val textRes: Int,
    val arg: Int = -1
) {
    fun text(ctx: Context): String =
        if (arg >= 0) ctx.getString(textRes, arg) else ctx.getString(textRes)

    @Composable
    fun localized(): String =
        if (arg >= 0) stringResource(textRes, arg) else stringResource(textRes)
}

data class Evaluation(val status: FeedbackStatus, val issues: List<RuleIssue>) {
    companion object {
        fun ok() = Evaluation(FeedbackStatus.OK, emptyList())
        fun noPerson() = Evaluation(
            FeedbackStatus.WARN,
            listOf(RuleIssue("NO_PERSON", FeedbackStatus.WARN, R.string.rule_no_person))
        )
    }
}

data class Thresholds(
    val kneeMin: Double = 80.0,
    val kneeMax: Double = 170.0,
    val torsoLeanMax: Double = 45.0,
    val valgusMax: Double = 0.35,
    val elbowMin: Double = 70.0,
    val elbowMax: Double = 165.0,
    val hipMin: Double = 60.0,
    val hipMax: Double = 175.0
)

private val DEFAULTS = Thresholds()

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
                if (knee < t.kneeMin - 15) issues += RuleIssue("KNEE_DEEP", FeedbackStatus.WARN, R.string.rule_knee_deep, knee.toInt())
            }
            pose.torsoLean()?.let { lean ->
                if (lean > t.torsoLeanMax) issues += RuleIssue("TORSO_LEAN", FeedbackStatus.BAD, R.string.rule_torso, lean.toInt())
            }
            pose.kneeValgus(Joints.L_KNEE)?.let { v ->
                if (v > t.valgusMax) issues += RuleIssue("KNEE_VALGUS", FeedbackStatus.BAD, R.string.rule_valgus)
            }
        }
        "pushup" -> {
            pose.hipAngle()?.let { hip ->
                if (hip < 150) issues += RuleIssue("HIP_SAG", FeedbackStatus.BAD, R.string.rule_hip_sag)
            }
        }
        "shoulder-press", "shoulder-flexion", "shoulder-rotation" -> {
            pose.torsoLean()?.let { lean ->
                if (lean > t.torsoLeanMax) issues += RuleIssue("LEAN_BACK", FeedbackStatus.WARN, R.string.rule_lean_back, lean.toInt())
            }
        }
        "romanian-deadlift", "bent-over-row" -> {
            pose.hipAngle()?.let { hip ->
                if (hip > t.hipMax) issues += RuleIssue("NO_HINGE", FeedbackStatus.WARN, R.string.rule_hinge)
                if (hip < t.hipMin) issues += RuleIssue("TOO_LOW", FeedbackStatus.WARN, R.string.rule_too_low)
            }
        }
        "plank" -> {
            pose.hipAngle()?.let { hip ->
                if (hip < 150) issues += RuleIssue("PLANK_LOW", FeedbackStatus.BAD, R.string.rule_plank_up)
                if (hip > 175) issues += RuleIssue("PLANK_HIGH", FeedbackStatus.WARN, R.string.rule_plank_down)
            }
        }
        "glute-bridge" -> {
            pose.hipAngle()?.let { hip ->
                if (hip < 140) issues += RuleIssue("LOW_BRIDGE", FeedbackStatus.WARN, R.string.rule_bridge)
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
