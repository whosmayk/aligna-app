package com.aligna.health.presentation.screens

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
import com.aligna.health.presentation.components.LevelChip
import com.aligna.health.presentation.components.ModeBadge
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.player.VideoPlayer
import com.aligna.health.presentation.vm.DetailViewModel

@Composable
fun ExerciseDetailScreen(
    exerciseId: String,
    onStart: () -> Unit,
    vm: DetailViewModel = hiltViewModel()
) {
    val ejercicio by vm.ejercicio(exerciseId).collectAsState(initial = null)
    val restSecs by vm.restSecs.collectAsState()
    val e = ejercicio
    if (e == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        // Landscape: video a la izquierda, contenido a la derecha.
        BoxWithConstraints(Modifier.weight(1f)) {
            val landscape = maxWidth > maxHeight
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        VideoPlayer(e.videoUrl, modifier = Modifier.fillMaxWidth().weight(1f).clip(MaterialTheme.shapes.medium))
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
                    VideoPlayer(e.videoUrl, modifier = Modifier.fillMaxWidth().height(220.dp).clip(MaterialTheme.shapes.medium))
                    DetailInfo(e = e, restSecs = restSecs, onRestSecs = { vm.setRestSecs(it) })
                }
            }
        }
        Surface(shadowElevation = 8.dp) {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) { Text(stringResource(R.string.action_start)) }
        }
    }
}

@Composable
private fun DetailInfo(e: com.aligna.health.domain.model.Ejercicio, restSecs: Int, onRestSecs: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(e.nombre, style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ModeBadge(e.modo)
            LevelChip(e.nivel)
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.extraSmall) {
                Text(e.zonaCuerpo, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(stringResource(R.string.detail_desc))
                Text(e.descripcion, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(stringResource(R.string.detail_key_points))
                e.puntosClave.forEach {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(stringResource(R.string.detail_ai_errors))
                e.erroresDetectables.forEach {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        RestDurationCard(current = restSecs, onPick = onRestSecs)
    }
}

@Composable
private fun RestDurationCard(current: Int, onPick: (Int) -> Unit) {
    var custom by remember(current) { mutableFloatStateOf(current.toFloat()) }
    var useCustom by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.rest_pick))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 90).forEach { s ->
                    FilterChip(
                        selected = !useCustom && current == s,
                        onClick = { useCustom = false; onPick(s) },
                        label = { Text(stringResource(R.string.rest_secs, s)) }
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = useCustom,
                    onClick = { useCustom = true; onPick(custom.toInt()) },
                    label = { Text(stringResource(R.string.rest_custom)) }
                )
                Text(
                    stringResource(R.string.rest_secs, custom.toInt()),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Slider(
                value = custom,
                onValueChange = { custom = it; if (useCustom) onPick(it.toInt()) },
                valueRange = 15f..300f,
                steps = 18
            )
        }
    }
}
