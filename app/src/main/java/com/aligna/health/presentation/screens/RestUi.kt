package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aligna.health.R

/** Tarjeta de descanso con cuenta atrás y acciones. */
@Composable
fun RestCountdownCard(
    restLeft: Int,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            Text(
                String.format("%02d:%02d", restLeft / 60, restLeft % 60),
                style = MaterialTheme.typography.displayLarge
            )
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
