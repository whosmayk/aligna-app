package com.aligna.health.presentation.animation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aligna.health.R
import com.aligna.health.presentation.theme.alignaTokens

private val PHASE_LABELS = mapOf(
    "up" to R.string.anim_up,
    "down" to R.string.anim_down,
    "open" to R.string.anim_open,
    "close" to R.string.anim_close,
    "hold" to R.string.anim_hold,
    "rest" to R.string.anim_rest
)

/** Demostración de un ejercicio con la fase actual debajo ("Sube", "Mantén"...). */
@Composable
fun ExerciseDemo(exerciseId: String, name: String, modifier: Modifier = Modifier) {
    var phase by remember(exerciseId) { mutableStateOf("") }
    Column(modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ExerciseAnimationPlayer(
            exerciseId = exerciseId,
            contentDescription = name,
            onPhase = { phase = it },
            modifier = Modifier.fillMaxWidth().weight(1f).clip(MaterialTheme.shapes.small)
        )
        Text(
            PHASE_LABELS[phase]?.let { stringResource(it) }.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = alignaTokens.neon,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
