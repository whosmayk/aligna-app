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
        fun poseUnclear() = Evaluation(
            FeedbackStatus.WARN,
            listOf(RuleIssue("POSE_UNCLEAR", FeedbackStatus.WARN, R.string.rule_pose_unclear))
        )
        fun unsupported() = Evaluation(
            FeedbackStatus.WARN,
            listOf(RuleIssue("EXERCISE_UNSUPPORTED", FeedbackStatus.WARN, R.string.rule_exercise_unsupported))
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
    val supported = exerciseId in setOf(
        "squat", "assisted-squat", "lunge", "pushup", "shoulder-press", "shoulder-flexion",
        "shoulder-rotation", "romanian-deadlift", "bent-over-row", "plank", "glute-bridge",
        "seated-knee-extension", "hip-abduction", "heel-raises"
    )
    if (!supported) return Evaluation.unsupported()
    val t = EXERCISE_THRESHOLDS[exerciseId] ?: DEFAULTS
    val issues = mutableListOf<RuleIssue>()
    when (exerciseId) {
        "squat", "assisted-squat", "lunge" -> {
            val knee = if (exerciseId == "lunge") {
                listOfNotNull(pose.kneeAngle(Joints.L_KNEE), pose.kneeAngle(Joints.R_KNEE)).minOrNull()
            } else pose.kneeAngle()
            val lean = pose.torsoLean()
            val valgus = listOfNotNull(
                pose.kneeValgus(Joints.L_KNEE), pose.kneeValgus(Joints.R_KNEE)
            ).maxOrNull()
            if (knee == null || lean == null || valgus == null) return Evaluation.poseUnclear()
            if (knee < t.kneeMin - 15) issues += RuleIssue("KNEE_DEEP", FeedbackStatus.WARN, R.string.rule_knee_deep, knee.toInt())
            if (lean > t.torsoLeanMax) issues += RuleIssue("TORSO_LEAN", FeedbackStatus.BAD, R.string.rule_torso, lean.toInt())
            if (valgus > t.valgusMax) issues += RuleIssue("KNEE_VALGUS", FeedbackStatus.BAD, R.string.rule_valgus)
        }
        "pushup" -> {
            val hip = pose.hipAngle() ?: return Evaluation.poseUnclear()
            pose.elbowAngle() ?: return Evaluation.poseUnclear()
            if (hip < 150) issues += RuleIssue("HIP_SAG", FeedbackStatus.BAD, R.string.rule_hip_sag)
            if (hip > 175) issues += RuleIssue("HIP_HIGH", FeedbackStatus.WARN, R.string.rule_plank_down)
        }
        "shoulder-press", "shoulder-flexion" -> {
            val lean = pose.torsoLean() ?: return Evaluation.poseUnclear()
            pose.shoulderElevation() ?: return Evaluation.poseUnclear()
            if (lean > t.torsoLeanMax) issues += RuleIssue("LEAN_BACK", FeedbackStatus.WARN, R.string.rule_lean_back, lean.toInt())
        }
        "shoulder-rotation" -> {
            val lean = pose.torsoLean() ?: return Evaluation.poseUnclear()
            val elbow = pose.elbowAngle() ?: return Evaluation.poseUnclear()
            if (lean > t.torsoLeanMax) issues += RuleIssue("LEAN_BACK", FeedbackStatus.WARN, R.string.rule_lean_back, lean.toInt())
            if (elbow < 65 || elbow > 115) issues += RuleIssue("ELBOW_POSITION", FeedbackStatus.WARN, R.string.rule_elbow_position)
        }
        "romanian-deadlift" -> {
            val hip = pose.hipAngle() ?: return Evaluation.poseUnclear()
            pose.torsoLean() ?: return Evaluation.poseUnclear()
            if (hip < t.hipMin) issues += RuleIssue("TOO_LOW", FeedbackStatus.WARN, R.string.rule_too_low)
        }
        "bent-over-row" -> {
            val hip = pose.hipAngle() ?: return Evaluation.poseUnclear()
            val elbow = pose.elbowAngle() ?: return Evaluation.poseUnclear()
            if (hip > 170) issues += RuleIssue("ROW_NO_HINGE", FeedbackStatus.WARN, R.string.rule_hinge)
            if (hip < t.hipMin) issues += RuleIssue("ROW_TOO_LOW", FeedbackStatus.WARN, R.string.rule_too_low)
            if (elbow < 45) issues += RuleIssue("ROW_ELBOW", FeedbackStatus.WARN, R.string.rule_elbow_position)
        }
        "plank" -> {
            val hip = pose.hipAngle() ?: return Evaluation.poseUnclear()
            if (hip < 150) issues += RuleIssue("PLANK_LOW", FeedbackStatus.BAD, R.string.rule_plank_up)
            if (hip > 175) issues += RuleIssue("PLANK_HIGH", FeedbackStatus.WARN, R.string.rule_plank_down)
        }
        "glute-bridge" -> {
            val hip = pose.hipAngle() ?: return Evaluation.poseUnclear()
            if (hip < 140) issues += RuleIssue("LOW_BRIDGE", FeedbackStatus.WARN, R.string.rule_bridge)
            if (hip > 175) issues += RuleIssue("BRIDGE_OVEREXTEND", FeedbackStatus.WARN, R.string.rule_lean_back)
        }
        "seated-knee-extension" -> {
            pose.kneeAngle() ?: return Evaluation.poseUnclear()
            val lean = pose.torsoLean() ?: return Evaluation.poseUnclear()
            if (lean > 25) issues += RuleIssue("SEATED_LEAN", FeedbackStatus.WARN, R.string.rule_torso, lean.toInt())
        }
        "hip-abduction" -> {
            val lean = pose.torsoLean() ?: return Evaluation.poseUnclear()
            if (lean > 20) issues += RuleIssue("HIP_ABDUCTION_LEAN", FeedbackStatus.WARN, R.string.rule_torso, lean.toInt())
        }
        "heel-raises" -> {
            val lean = pose.torsoLean() ?: return Evaluation.poseUnclear()
            if (!pose.isVisible(Joints.L_ANKLE, Joints.L_HEEL, Joints.L_FOOT_INDEX) &&
                !pose.isVisible(Joints.R_ANKLE, Joints.R_HEEL, Joints.R_FOOT_INDEX)
            ) return Evaluation.poseUnclear()
            if (lean > 20) issues += RuleIssue("HEEL_RAISE_LEAN", FeedbackStatus.WARN, R.string.rule_lean_back, lean.toInt())
        }
        else -> return Evaluation.unsupported()
    }
    val worst = issues.maxByOrNull { it.status.ordinal }?.status ?: FeedbackStatus.OK
    return Evaluation(worst, issues)
}
