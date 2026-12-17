package com.aligna.health.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aligna.health.analysis.FeedbackStatus
import com.aligna.health.analysis.POSE_CONNECTIONS
import com.aligna.health.analysis.Pose
import com.aligna.health.presentation.theme.alignaTokens

@Composable
fun PoseOverlay(
    pose: Pose?,
    status: FeedbackStatus,
    isFrontCamera: Boolean = true,
    modifier: Modifier = Modifier,
    imageAspect: Float? = null
) {
    val tokens = alignaTokens
    val color = when (status) {
        FeedbackStatus.OK -> tokens.ok
        FeedbackStatus.WARN -> tokens.warn
        FeedbackStatus.BAD -> tokens.bad
    }
    Canvas(modifier.fillMaxSize()) {
        if (pose == null || pose.size < 33) return@Canvas
        // Mismo recorte que PreviewView FILL_CENTER: escalar la imagen y centrarla.
        val aspect = imageAspect ?: (size.width / size.height)
        val h = maxOf(size.height, size.width / aspect)
        val w = h * aspect
        val dx = (size.width - w) / 2f
        val dy = (size.height - h) / 2f
        POSE_CONNECTIONS.forEach { (a, b) ->
            if (a < 11 || b < 11) return@forEach
            val pa = pose.getOrNull(a) ?: return@forEach
            val pb = pose.getOrNull(b) ?: return@forEach
            if (pa.visibility < 0.3f || pb.visibility < 0.3f) return@forEach
            val ax = if (isFrontCamera) 1f - pa.x else pa.x
            val bx = if (isFrontCamera) 1f - pb.x else pb.x
            drawLine(
                color = color,
                start = Offset(dx + ax * w, dy + pa.y * h),
                end = Offset(dx + bx * w, dy + pb.y * h),
                strokeWidth = 8f
            )
        }
        pose.forEachIndexed { index, it ->
            if (index >= 11 && it.visibility >= 0.3f) {
                val cx = if (isFrontCamera) 1f - it.x else it.x
                drawCircle(color = Color.White, radius = 10f, center = Offset(dx + cx * w, dy + it.y * h))
                drawCircle(
                    color = color, radius = 10f, center = Offset(dx + cx * w, dy + it.y * h),
                    style = Stroke(width = 4f)
                )
            }
        }
    }
}
