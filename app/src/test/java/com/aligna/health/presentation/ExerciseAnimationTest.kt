package com.aligna.health.presentation

import com.aligna.health.data.seed.ExerciseSeed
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
    fun everySeedExerciseHasAnAnimation() {
        assertEquals(ExerciseSeed.all.map { it.id }.toSet(), all.map { it.id }.toSet())
    }

    @Test
    fun limbsKeepTheirLengthBetweenFrames() {
        val bones = listOf("r_hip" to "r_knee", "r_knee" to "r_ankle", "r_shoulder" to "r_elbow", "r_elbow" to "r_wrist")
        for (animation in all) {
            for ((a, b) in bones) {
                // El antebrazo de la rotación gira hacia la cámara: de frente se acorta.
                if (animation.id == "shoulder-rotation" && a == "r_elbow") continue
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
                    val margin = if (joint == "head") 9f else 0f
                    assertTrue(
                        "${animation.id} $joint",
                        p.x - margin >= x && p.x + margin <= x + w && p.y - margin >= y && p.y + margin <= y + h
                    )
                    val before = previous[joint]
                    assertTrue("${animation.id} $joint salta", hypot(p.x - before.x, p.y - before.y) < 3f)
                }
                previous = pose
            }
        }
    }
}
