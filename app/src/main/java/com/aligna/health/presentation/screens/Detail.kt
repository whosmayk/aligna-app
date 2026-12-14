package com.aligna.health.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Modo
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.NeonBadge
import com.aligna.health.presentation.components.SectionLabel
import com.aligna.health.presentation.components.SegmentedControl
import com.aligna.health.presentation.player.VideoPlayer
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.DetailViewModel

@Composable
fun ExerciseDetailScreen(
    exerciseId: String,
    onStart: () -> Unit,
    vm: DetailViewModel = hiltViewModel()
) {
    val ejercicio by vm.ejercicio(exerciseId).collectAsState(initial = null)
    val restSecs by vm.restSecs.collectAsState()
    val tokens = alignaTokens
    val e = ejercicio
    if (e == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = tokens.neon)
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        // Landscape: video a la izquierda, contenido a la derecha.
        BoxWithConstraints(Modifier.weight(1f)) {
            val landscape = this.maxWidth > this.maxHeight
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        VideoPlayer(
                            e.videoUrl,
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(8.dp).clip(MaterialTheme.shapes.small)
                        )
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        DetailInfo(e = e, restSecs = restSecs, onRestSecs = { vm.setRestSecs(it) })
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard {
                        VideoPlayer(
                            e.videoUrl,
                            modifier = Modifier.fillMaxWidth().height(220.dp).padding(8.dp).clip(MaterialTheme.shapes.small)
                        )
                    }
                    DetailInfo(e = e, restSecs = restSecs, onRestSecs = { vm.setRestSecs(it) })
                }
            }
        }
        // CTA flotante glass.
        Surface(
            color = tokens.glass,
            border = BorderStroke(1.dp, tokens.glassBorder),
            shape = MaterialTheme.shapes.large
        ) {
            AlignaButton(
                text = stringResource(R.string.action_start),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
        }
    }
}

@Composable
private fun DetailInfo(e: com.aligna.health.domain.model.Ejercicio, restSecs: Int, onRestSecs: (Int) -> Unit) {
    val tokens = alignaTokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(e.nombre, style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NeonBadge(
                stringResource(
                    if (e.modo == Modo.REHABILITACION) R.string.mode_short_rehab
                    else R.string.mode_short_training
                )
            )
            NeonBadge(stringResource(R.string.level_n, e.nivel))
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.extraSmall) {
                Text(e.zonaCuerpo, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
            }
        }
        GlassCard {
            Column(Modifier.padding(20.dp)) {
                SectionLabel(stringResource(R.string.detail_desc))
                Text(e.descripcion, style = MaterialTheme.typography.bodyMedium)
            }
        }
        RestDurationCard(current = restSecs, onPick = onRestSecs)
        GlassCard {
            Column(Modifier.padding(20.dp)) {
                SectionLabel(stringResource(R.string.detail_key_points))
                e.puntosClave.forEach {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = tokens.neon,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        GlassCard {
            Column(Modifier.padding(20.dp)) {
                SectionLabel(stringResource(R.string.detail_ai_errors))
                e.erroresDetectables.forEach {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = tokens.warn,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RestDurationCard(current: Int, onPick: (Int) -> Unit) {
    val tokens = alignaTokens
    var custom by remember(current) { mutableFloatStateOf(current.toFloat()) }
    var useCustom by remember { mutableStateOf(false) }
    val presets = listOf(30, 60, 90)
    GlassCard {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(stringResource(R.string.rest_pick))
            SegmentedControl(
                options = presets.map { stringResource(R.string.rest_secs, it) } +
                    listOf(stringResource(R.string.rest_custom)),
                selected = if (useCustom) setOf(3)
                else presets.indexOf(current).takeIf { it >= 0 }?.let { setOf(it) } ?: emptySet(),
                onToggle = { i ->
                    if (i < 3) {
                        useCustom = false
                        onPick(presets[i])
                    } else {
                        useCustom = true
                        onPick(custom.toInt())
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(R.string.rest_secs, custom.toInt()),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.neon,
                    modifier = Modifier.weight(1f)
                )
            }
            Slider(
                value = custom,
                onValueChange = { custom = it; if (useCustom) onPick(it.toInt()) },
                valueRange = 15f..300f,
                steps = 18,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.neon,
                    activeTrackColor = tokens.neon,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
