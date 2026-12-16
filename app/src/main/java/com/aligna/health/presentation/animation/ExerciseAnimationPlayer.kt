package com.aligna.health.presentation.animation

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aligna.health.presentation.theme.alignaTokens
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class FigureStyle {
    /** Figura con volumen. */
    BODY,
    /** Esqueleto como el que la cámara dibuja sobre el usuario. */
    NEON
}

private class Palette(val background: Color, val ink: Color, val far: Color, val accent: Color, val floor: Color)

/**
 * Reproduce en bucle la animación de [exerciseId]. Funciona sin red.
 * [speed] 1 es normal y 0 la detiene; [onPhase] avisa al cambiar de fase (up, hold, down, rest).
 */
@Composable
fun ExerciseAnimationPlayer(
    exerciseId: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    style: FigureStyle = FigureStyle.BODY,
    speed: Float = 1f,
    onPhase: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val animation = remember(exerciseId) { ExerciseAnimation.load(context, exerciseId) }
    var progress by remember(exerciseId) { mutableFloatStateOf(0f) }
    LaunchedEffect(animation, speed) {
        var last = 0L
        var phase = ""
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    progress = (progress + (now - last) / 1e6f * speed / animation.durationMs) % 1f
                }
                last = now
                val current = animation.phaseAt(progress)
                if (current != phase) {
                    phase = current
                    onPhase(current)
                }
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    val palette = Palette(
        background = scheme.surface,
        ink = scheme.onSurface,
        far = lerp(scheme.onSurface, scheme.surface, 0.62f),
        accent = alignaTokens.neon,
        floor = scheme.outline
    )
    Canvas(modifier.semantics { this.contentDescription = contentDescription }) {
        clipRect {
            drawRect(palette.background)
            val (bx, by, bw, bh) = animation.viewBox
            val k = minOf(size.width / bw, size.height / bh)
            withTransform({
                translate((size.width - bw * k) / 2 - bx * k, (size.height - bh * k) / 2 - by * k)
                scale(k, k, pivot = Offset.Zero)
            }) {
                line(Joint(bx + 4, animation.floorY + 1), Joint(bx + bw - 4, animation.floorY + 1), 1.6f, palette.floor)
                val pose = animation.poseAt(progress)
                when (style) {
                    FigureStyle.BODY -> body(animation, pose, palette)
                    FigureStyle.NEON -> neon(animation, pose, palette)
                }
                if ("dumbbells" in animation.props) dumbbells(pose, palette.accent)
            }
        }
    }
}

private fun Joint.offset() = Offset(x, y)

private fun DrawScope.disc(p: Joint, r: Float, color: Color) = drawCircle(color, r, p.offset())

private fun DrawScope.line(a: Joint, b: Joint, width: Float, color: Color) =
    drawLine(color, a.offset(), b.offset(), strokeWidth = width, cap = StrokeCap.Round)

/** Cápsula con un radio distinto en cada extremo. */
private fun DrawScope.capsule(a: Joint, b: Joint, ra: Float, rb: Float, color: Color) {
    disc(a, ra, color)
    disc(b, rb, color)
    val d = hypot(b.x - a.x, b.y - a.y)
    if (d <= kotlin.math.abs(ra - rb)) return
    val angle = atan2(b.y - a.y, b.x - a.x)
    val phi = acos((ra - rb) / d)
    fun edge(p: Joint, r: Float, t: Float) = Offset(p.x + r * cos(t), p.y + r * sin(t))
    val path = Path()
    val start = edge(a, ra, angle + phi)
    path.moveTo(start.x, start.y)
    listOf(edge(b, rb, angle + phi), edge(b, rb, angle - phi), edge(a, ra, angle - phi))
        .forEach { path.lineTo(it.x, it.y) }
    path.close()
    drawPath(path, color)
}

/** Forma del cuerpo: cápsula si tiene [b], círculo si no. */
private class Part(val a: Joint, val b: Joint?, val ra: Float, val rb: Float, val color: Color)

private fun limb(a: Joint, b: Joint, ra: Float, rb: Float, color: Color) = Part(a, b, ra, rb, color)

private fun ball(a: Joint, r: Float, color: Color) = Part(a, null, r, r, color)

/** Cada grupo se pinta dos veces: primero un borde del color del fondo, luego el relleno. */
private fun DrawScope.group(background: Color, parts: List<Part>) {
    for (pad in floatArrayOf(1.3f, 0f)) {
        for (s in parts) {
            val color = if (pad > 0f) background else s.color
            if (s.b != null) capsule(s.a, s.b, s.ra + pad, s.rb + pad, color) else disc(s.a, s.ra + pad, color)
        }
    }
}

private fun DrawScope.body(animation: ExerciseAnimation, pose: ExerciseAnimation.Pose, c: Palette) {
    val muscles = animation.muscles
    val hot = lerp(c.ink, c.accent, 0.3f + 0.7f * pose.effort)
    fun tint(muscle: String, base: Color, far: Boolean) = if (muscle in muscles && !far) hot else base
    fun leg(s: String, far: Boolean): List<Part> {
        val color = if (far) c.far else c.ink
        return listOf(
            limb(pose["${s}_hip"], pose["${s}_knee"], 7.2f, 4.8f, tint("thigh", color, far)),
            limb(pose["${s}_knee"], pose["${s}_ankle"], 4.9f, 3f, color),
            limb(pose["${s}_ankle"], pose["${s}_toe"], 3f, 2.1f, color)
        )
    }
    fun arm(s: String, far: Boolean): List<Part> {
        val color = if (far) c.far else c.ink
        val parts = mutableListOf(
            limb(pose["${s}_shoulder"], pose["${s}_elbow"], 4.8f, 3.5f, tint("upperarm", color, far)),
            limb(pose["${s}_elbow"], pose["${s}_wrist"], 3.6f, 2.3f, color),
            ball(pose["${s}_wrist"], 2.9f, color)
        )
        if ("shoulder" in muscles && !far) parts += ball(pose["${s}_shoulder"], 6f, hot)
        return parts
    }
    val head = listOf(limb(pose["neck"], pose["head"], 3.8f, 3.8f, c.ink), ball(pose["head"], 9f, c.ink))

    if (animation.isSideView) {
        group(c.background, leg("l", true))
        group(c.background, arm("l", true))
        group(c.background, head)
        group(c.background, listOf(limb(pose["neck"], pose["pelvis"], 9.6f, 8f, c.ink)))
        group(c.background, leg("r", false))
        if ("glutes" in muscles) disc(pose["pelvis"], 8f, hot)
        group(c.background, arm("r", false))
    } else {
        group(c.background, leg("l", false))
        group(c.background, leg("r", false))
        group(c.background, head)
        val torso = listOf(pose["l_shoulder"], pose["r_shoulder"], pose["r_hip"], pose["l_hip"])
        val path = Path()
        path.moveTo(torso[0].x, torso[0].y)
        torso.drop(1).forEach { path.lineTo(it.x, it.y) }
        path.close()
        drawPath(path, c.ink)
        torso.forEachIndexed { i, p -> capsule(p, torso[(i + 1) % torso.size], 5.5f, 5.5f, c.ink) }
        group(c.background, arm("l", false))
        group(c.background, arm("r", false))
    }
}

private class Bone(val a: Joint, val b: Joint, val far: Boolean, val hot: Boolean)

private fun DrawScope.neon(animation: ExerciseAnimation, pose: ExerciseAnimation.Pose, c: Palette) {
    val side = animation.isSideView
    val bones = mutableListOf<Bone>()
    fun add(a: String, b: String, far: Boolean = false, muscle: String? = null) {
        bones += Bone(pose[a], pose[b], far, !far && muscle != null && muscle in animation.muscles)
    }
    for (s in listOf("l", "r")) {
        val far = side && s == "l"
        add("${s}_hip", "${s}_knee", far, "thigh")
        add("${s}_knee", "${s}_ankle", far)
        add("${s}_ankle", "${s}_toe", far)
        add("${s}_shoulder", "${s}_elbow", far, "upperarm")
        add("${s}_elbow", "${s}_wrist", far)
    }
    add("neck", "head")
    if (side) {
        add("neck", "pelvis")
    } else {
        add("l_shoulder", "r_shoulder")
        add("l_hip", "r_hip")
        add("l_shoulder", "l_hip")
        add("r_shoulder", "r_hip")
    }
    for (b in bones) {
        if (!b.far) {
            val alpha = if (b.hot) 0.18f + 0.3f * pose.effort else 0.14f
            line(b.a, b.b, if (b.hot) 11f else 7f, c.accent.copy(alpha = alpha))
        }
        line(b.a, b.b, if (b.hot) 4.6f else 3f, if (b.far) c.far else c.accent)
    }
    for (s in listOf("l", "r")) {
        val far = side && s == "l"
        for (name in listOf("shoulder", "elbow", "wrist", "hip", "knee", "ankle")) {
            val p = pose["${s}_$name"]
            disc(p, 3f, if (far) c.far else c.accent)
            disc(p, 1.7f, if (far) c.background else Color.White)
        }
    }
    disc(pose["head"], 8.5f, c.accent)
    disc(pose["head"], 6.4f, c.background)
}

private fun DrawScope.dumbbells(pose: ExerciseAnimation.Pose, color: Color) {
    for (s in listOf("l", "r")) {
        val p = pose["${s}_wrist"]
        line(Joint(p.x - 7, p.y), Joint(p.x + 7, p.y), 2.4f, color)
        for (dx in listOf(-7f, 7f)) line(Joint(p.x + dx, p.y - 4), Joint(p.x + dx, p.y + 4), 4f, color)
    }
}
