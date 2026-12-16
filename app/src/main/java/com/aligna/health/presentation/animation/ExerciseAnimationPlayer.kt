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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aligna.health.presentation.theme.alignaTokens
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private class Palette(val background: Color, val ink: Color, val far: Color, val accent: Color, val floor: Color)

/**
 * Reproduce en bucle la animación de [exerciseId]. Funciona sin red.
 * [onPhase] avisa al cambiar de fase (up, down, open, close, hold, rest).
 */
@Composable
fun ExerciseAnimationPlayer(
    exerciseId: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onPhase: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val animation = remember(exerciseId) { ExerciseAnimation.load(context, exerciseId) }
    var progress by remember(exerciseId) { mutableFloatStateOf(0f) }
    LaunchedEffect(animation) {
        var last = 0L
        var phase = ""
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    progress = (progress + (now - last) / 1e6f / animation.durationMs) % 1f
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
    // En tema claro una figura casi negra pesa demasiado y apaga el resaltado.
    val light = scheme.surface.luminance() > 0.5f
    val palette = Palette(
        background = scheme.surface,
        ink = lerp(scheme.onSurface, scheme.surface, if (light) 0.52f else 0f),
        far = lerp(scheme.onSurface, scheme.surface, if (light) 0.74f else 0.62f),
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
                animation.shapes.forEach { (x1, y1, x2, y2, width) ->
                    line(Joint(x1, y1), Joint(x2, y2), width, palette.floor)
                }
                val pose = animation.poseAt(progress)
                body(animation, pose, palette)
                if ("dumbbells" in animation.props) dumbbells(pose, palette.accent)
                if ("barbell" in animation.props) barbell(pose, palette.accent, palette.background)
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
    val hot = lerp(c.ink, c.accent, 0.55f + 0.45f * pose.effort)
    fun works(muscle: String, side: String) = muscle in muscles && side in animation.sides
    fun leg(s: String, far: Boolean): List<Part> {
        val color = if (far) c.far else c.ink
        fun tint(muscle: String) = if (works(muscle, s)) hot else color
        return listOf(
            limb(pose["${s}_hip"], pose["${s}_knee"], 7.2f, 4.8f, tint("thigh")),
            limb(pose["${s}_knee"], pose["${s}_ankle"], 4.9f, 3f, tint("calf")),
            limb(pose["${s}_ankle"], pose["${s}_toe"], 3f, 2.1f, color)
        )
    }
    fun arm(s: String, far: Boolean): List<Part> {
        val color = if (far) c.far else c.ink
        val parts = mutableListOf(
            limb(pose["${s}_shoulder"], pose["${s}_elbow"], 4.8f, 3.5f, if (works("upperarm", s)) hot else color),
            limb(pose["${s}_elbow"], pose["${s}_wrist"], 3.6f, 2.3f, color),
            ball(pose["${s}_wrist"], 2.9f, color)
        )
        if (works("shoulder", s)) parts += ball(pose["${s}_shoulder"], 6f, hot)
        return parts
    }
    val head = listOf(limb(pose["neck"], pose["head"], 3.8f, 3.8f, c.ink), ball(pose["head"], 9f, c.ink))

    if (animation.isSideView) {
        group(c.background, leg("l", true))
        group(c.background, arm("l", true))
        group(c.background, head)
        val neck = pose["neck"]
        val pelvis = pose["pelvis"]
        val torso = mutableListOf(limb(neck, pelvis, 9.6f, 8f, c.ink))
        fun along(t: Float) = Joint(neck.x + (pelvis.x - neck.x) * t, neck.y + (pelvis.y - neck.y) * t)
        group(c.background, torso)
        if ("back" in muscles) capsule(along(0.12f), along(0.55f), 7f, 6.4f, hot)
        if ("core" in muscles) capsule(along(0.45f), along(0.9f), 6.6f, 6f, hot)
        group(c.background, leg("r", false))
        if ("glutes" in muscles) disc(pelvis, 8f, hot)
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
        for (s in animation.sides) if ("hips" in muscles) disc(pose["${s}_hip"], 6.5f, hot)
        group(c.background, arm("l", false))
        group(c.background, arm("r", false))
    }
}

private fun DrawScope.dumbbells(pose: ExerciseAnimation.Pose, color: Color) {
    for (s in listOf("l", "r")) {
        val p = pose["${s}_wrist"]
        line(Joint(p.x - 7, p.y), Joint(p.x + 7, p.y), 2.4f, color)
        for (dx in listOf(-7f, 7f)) line(Joint(p.x + dx, p.y - 4), Joint(p.x + dx, p.y + 4), 4f, color)
    }
}

/** Barra vista de perfil: el disco queda a la altura de la mano. */
private fun DrawScope.barbell(pose: ExerciseAnimation.Pose, color: Color, background: Color) {
    val p = pose["r_wrist"]
    disc(p, 10f, color)
    disc(p, 7f, background)
    disc(p, 2.5f, color)
}
