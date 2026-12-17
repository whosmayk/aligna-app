package com.aligna.health.presentation.animation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Punto en las unidades del viewBox de la animación. */
data class Joint(val x: Float, val y: Float)

data class AnimationPhase(val from: Float, val name: String)

/**
 * Animación de un ejercicio, leída de `shared/animations/<id>.json` (compartido con iOS).
 * Los fotogramas están repartidos por igual en [durationMs] y la secuencia se repite.
 * El diseño de las poses vive en `tools/animations/generate.py`.
 */
data class ExerciseAnimation(
    val id: String,
    val isSideView: Boolean,
    /** x, y, ancho, alto. */
    val viewBox: List<Float>,
    val floorY: Float,
    val durationMs: Int,
    val muscles: Set<String>,
    /** Lados ("l", "r") cuyos músculos se resaltan. */
    val sides: Set<String>,
    val props: Set<String>,
    /** Mobiliario de fondo: líneas [x1, y1, x2, y2, grosor]. */
    val shapes: List<FloatArray>,
    val phases: List<AnimationPhase>,
    val joints: List<String>,
    private val effort: List<Float>,
    private val frames: List<FloatArray>
) {
    class Pose(private val joints: Map<String, Joint>, val effort: Float) {
        operator fun get(name: String): Joint = joints.getValue(name)
    }

    /** Pose interpolada en [progress] (0 a 1 de una repetición). */
    fun poseAt(progress: Float): Pose {
        val x = progress.mod(1f) * frames.size
        val i = x.toInt() % frames.size
        val j = (i + 1) % frames.size
        val f = x - x.toInt()
        fun mix(a: Float, b: Float) = a + (b - a) * f
        val points = joints.indices.associate { k ->
            joints[k] to Joint(
                mix(frames[i][2 * k], frames[j][2 * k]),
                mix(frames[i][2 * k + 1], frames[j][2 * k + 1])
            )
        }
        return Pose(points, mix(effort[i], effort[j]))
    }

    fun phaseAt(progress: Float): String {
        val t = progress.mod(1f)
        return (phases.lastOrNull { it.from <= t } ?: phases.first()).name
    }

    companion object {
        fun load(context: Context, exerciseId: String): ExerciseAnimation =
            context.assets.open("animations/$exerciseId.json")
                .bufferedReader().use { parse(it.readText()) }

        fun parse(json: String): ExerciseAnimation {
            val o = JSONObject(json)
            fun JSONArray.floats() = FloatArray(length()) { getDouble(it).toFloat() }
            fun JSONArray.strings() = List(length()) { getString(it) }
            val joints = o.getJSONArray("joints").strings()
            val rawFrames = o.getJSONArray("frames")
            val frames = List(rawFrames.length()) { rawFrames.getJSONArray(it).floats() }
            val effort = o.getJSONArray("effort").floats().toList()
            require(frames.isNotEmpty() && frames.all { it.size == joints.size * 2 })
            require(effort.size == frames.size)
            val phases = o.getJSONArray("phases")
            return ExerciseAnimation(
                id = o.getString("id"),
                isSideView = o.getString("view") == "side",
                viewBox = o.getJSONArray("viewBox").floats().toList(),
                floorY = o.getDouble("floorY").toFloat(),
                durationMs = o.getInt("durationMs"),
                muscles = o.getJSONArray("muscles").strings().toSet(),
                sides = o.getJSONArray("sides").strings().toSet(),
                props = o.getJSONArray("props").strings().toSet(),
                shapes = o.getJSONArray("shapes").let { a -> List(a.length()) { a.getJSONArray(it).floats() } },
                phases = List(phases.length()) {
                    val p = phases.getJSONObject(it)
                    AnimationPhase(p.getDouble("from").toFloat(), p.getString("name"))
                },
                joints = joints,
                effort = effort,
                frames = frames
            )
        }
    }
}
