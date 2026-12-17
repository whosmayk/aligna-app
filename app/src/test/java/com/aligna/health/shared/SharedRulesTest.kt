package com.aligna.health.shared

import com.aligna.health.analysis.*
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Pruebas de oro compartidas con iOS: Android debe cumplir lo que describe shared/. */
class SharedRulesTest {

    private fun cases(name: String) = JSONArray(File("../shared/golden/$name").readText())
        .let { array -> (0 until array.length()).map { array.getJSONObject(it) } }

    private fun pose(points: JSONArray): Pose = (0 until points.length()).map { i ->
        val p = points.getJSONArray(i)
        PosePoint(
            x = p.getDouble(0).toFloat(),
            y = p.getDouble(1).toFloat(),
            z = p.getDouble(2).toFloat(),
            visibility = p.getDouble(3).toFloat()
        )
    }

    @Test
    fun rules_matchGolden() {
        cases("rules.json").forEach { c ->
            val name = c.getString("name")
            val input = c.optJSONArray("pose")?.let(::pose)
            val result = evaluatePose(c.getString("exercise"), input)
            val expected = c.getJSONObject("expected")
            val codes = expected.getJSONArray("codes").let { a -> (0 until a.length()).map(a::getString) }
            assertEquals(name, codes, result.issues.map { it.code })
            assertEquals(name, expected.getString("status"), result.status.name)
        }
    }

    @Test
    fun repProgress_matchesGolden() {
        cases("reps.json").forEach { c ->
            val name = c.getString("name")
            val exercise = c.getString("exercise")
            val input = pose(c.getJSONArray("pose"))
            val result = when (c.optString("side")) {
                "left" -> repProgressForSide(exercise, input, sideOf(exercise, left = true))
                "right" -> repProgressForSide(exercise, input, sideOf(exercise, left = false))
                else -> repProgress(exercise, input)
            }
            if (c.isNull("expected")) assertEquals(name, null, result)
            else assertEquals(name, c.getDouble("expected"), result?.toDouble() ?: -1.0, 0.02)
        }
    }

    private fun sideOf(exercise: String, left: Boolean) = when (exercise) {
        "shoulder-rotation" -> if (left) Joints.L_ELBOW else Joints.R_ELBOW
        "hip-abduction" -> if (left) Joints.L_HIP else Joints.R_HIP
        else -> if (left) Joints.L_KNEE else Joints.R_KNEE
    }
}
