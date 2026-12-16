package com.aligna.health.presentation

import com.aligna.health.presentation.animation.ExerciseAnimation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.hypot

class ExerciseAnimationTest {

    // Gradle ejecuta las pruebas desde app/.
    private val all = File("../shared/animations").listFiles { f -> f.extension == "json" }!!
        .map { ExerciseAnimation.parse(it.readText()) }

    @Test
    fun sampleExercisesParse() {
        assertEquals(setOf("glute-bridge", "squat", "shoulder-press"), all.map { it.id }.toSet())
    }

    @Test
    fun limbsKeepTheirLengthBetweenFrames() {
        val bones = listOf("r_hip" to "r_knee", "r_knee" to "r_ankle", "r_shoulder" to "r_elbow", "r_elbow" to "r_wrist")
        for (animation in all) {
            for ((a, b) in bones) {
                val lengths = (0 until 400).map {
                    val pose = animation.poseAt(it / 400f)
                    hypot(pose[a].x - pose[b].x, pose[a].y - pose[b].y)
                }
                assertTrue("${animation.id} $a-$b", lengths.max() - lengths.min() < 1.2f)
            }
        }
    }

    @Test
    fun loopIsContinuousAndInsideTheViewBox() {
        for (animation in all) {
            val (x, y, w, h) = animation.viewBox
            var previous = animation.poseAt(0.9975f)
            for (i in 0 until 400) {
                val pose = animation.poseAt(i / 400f)
                for (joint in animation.joints) {
                    val p = pose[joint]
                    assertTrue("${animation.id} $joint", p.x in x..(x + w) && p.y in y..(y + h))
                    val before = previous[joint]
                    assertTrue("${animation.id} $joint salta", hypot(p.x - before.x, p.y - before.y) < 2f)
                }
                previous = pose
            }
        }
    }
}
