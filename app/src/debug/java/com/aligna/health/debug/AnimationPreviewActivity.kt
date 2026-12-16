package com.aligna.health.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aligna.health.presentation.animation.ExerciseAnimationPlayer
import com.aligna.health.presentation.animation.FigureStyle
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.SegmentedControl
import com.aligna.health.presentation.theme.AlignaTheme
import com.aligna.health.presentation.theme.alignaTokens

private val SAMPLES = listOf(
    "glute-bridge" to "Puente de glúteo",
    "squat" to "Sentadilla",
    "shoulder-press" to "Press de hombro"
)
private val PHASES = mapOf("up" to "Sube", "hold" to "Mantén", "down" to "Baja", "rest" to "Descansa")
private val SPEEDS = listOf(1f, 0.5f, 0f)

class AnimationPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlignaTheme(darkTheme = true) { AnimationGallery() } }
    }
}

@Composable
private fun AnimationGallery() {
    var style by rememberSaveable { mutableStateOf(FigureStyle.BODY) }
    var speed by rememberSaveable { mutableStateOf(1f) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Animaciones (prueba)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                SegmentedControl(
                    options = listOf("A · Cuerpo", "B · Neón"),
                    selected = setOf(style.ordinal),
                    onToggle = { style = FigureStyle.entries[it] }
                )
                SegmentedControl(
                    options = listOf("Normal", "Lento", "Pausa"),
                    selected = setOf(SPEEDS.indexOf(speed)),
                    onToggle = { speed = SPEEDS[it] }
                )
            }
        }
        items(SAMPLES, key = { it.first }) { (id, name) -> SampleCard(id, name, style, speed) }
    }
}

@Composable
private fun SampleCard(id: String, name: String, style: FigureStyle, speed: Float) {
    var phase by remember { mutableStateOf("") }
    GlassCard {
        Column(Modifier.padding(12.dp)) {
            ExerciseAnimationPlayer(
                exerciseId = id,
                contentDescription = name,
                style = style,
                speed = speed,
                onPhase = { phase = it },
                modifier = Modifier.fillMaxWidth().aspectRatio(1.3f)
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(PHASES[phase].orEmpty(), style = MaterialTheme.typography.labelLarge, color = alignaTokens.neon)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun AnimationGalleryPreview() {
    AlignaTheme(darkTheme = true) { AnimationGallery() }
}
