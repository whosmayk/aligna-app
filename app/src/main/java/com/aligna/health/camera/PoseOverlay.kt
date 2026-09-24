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
fun PoseOverlay(pose: Pose?, status: FeedbackStatus, modifier: Modifier = Modifier) {
    val tokens = alignaTokens
    val color = when (status) {
        FeedbackStatus.OK -> tokens.ok
        FeedbackStatus.WARN -> tokens.warn
        FeedbackStatus.BAD -> tokens.bad
    }
    Canvas(modifier.fillMaxSize()) {
        if (pose == null || pose.size < 33) return@Canvas
        val w = size.width
        val h = size.height
        POSE_CONNECTIONS.forEach { (a, b) ->
            val pa = pose.getOrNull(a) ?: return@forEach
            val pb = pose.getOrNull(b) ?: return@forEach
            if (pa.visibility < 0.3f || pb.visibility < 0.3f) return@forEach
            drawLine(
                color = color,
                start = Offset(pa.x * w, pa.y * h),
                end = Offset(pb.x * w, pb.y * h),
                strokeWidth = 8f
            )
        }
        pose.forEach {
            if (it.visibility >= 0.3f) {
                drawCircle(color = Color.White, radius = 10f, center = Offset(it.x * w, it.y * h))
                drawCircle(
                    color = color, radius = 10f, center = Offset(it.x * w, it.y * h),
                    style = Stroke(width = 4f)
                )
            }
        }
    }
}
