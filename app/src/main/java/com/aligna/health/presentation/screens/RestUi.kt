package com.aligna.health.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aligna.health.R

/** Tarjeta de descanso con anillo de cuenta atrás y acciones. */
@Composable
fun RestCountdownCard(
    restLeft: Int,
    restTotal: Int,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frac = if (restTotal > 0) (restLeft.toFloat() / restTotal).coerceIn(0f, 1f) else 0f
    val track = MaterialTheme.colorScheme.surfaceVariant
    val progress = MaterialTheme.colorScheme.primary
    Card(modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.session_rest),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(216.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(track, -90f, 360f, false, style = Stroke(12.dp.toPx()))
                    drawArc(progress, -90f, 360f * frac, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                }
                Text(
                    String.format("%02d:%02d", restLeft / 60, restLeft % 60),
                    style = MaterialTheme.typography.displayLarge
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAdd30) { Text(stringResource(R.string.rest_add_30)) }
                Button(onClick = onSkip) { Text(stringResource(R.string.rest_skip)) }
            }
            OutlinedButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_finish))
            }
        }
    }
}
