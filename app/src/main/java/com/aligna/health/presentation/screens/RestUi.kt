package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aligna.health.R
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ProgressRing
import com.aligna.health.presentation.theme.alignaTokens

/** Descanso full-screen: anillo gigante neón + acciones. */
@Composable
fun RestCountdownCard(
    restLeft: Int,
    restTotal: Int,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = alignaTokens
    val frac = if (restTotal > 0) (restLeft.toFloat() / restTotal).coerceIn(0f, 1f) else 0f
    GlassCard(modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.session_rest),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.neon
            )
            ProgressRing(
                fraction = frac,
                size = 240.dp,
                stroke = 14.dp
            ) {
                Text(
                    String.format(java.util.Locale.getDefault(), "%02d:%02d", restLeft / 60, restLeft % 60),
                    style = MaterialTheme.typography.displayMedium,
                    color = tokens.neon
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlignaButton(
                    text = stringResource(R.string.rest_add_30),
                    onClick = onAdd30,
                    modifier = Modifier.weight(1f),
                    style = AlignaButtonStyle.Ghost
                )
                AlignaButton(
                    text = stringResource(R.string.rest_continue),
                    onClick = onSkip,
                    modifier = Modifier.weight(1f)
                )
            }
            AlignaButton(
                text = stringResource(R.string.action_finish_exercise),
                onClick = onFinish,
                style = AlignaButtonStyle.Text
            )
        }
    }
}
