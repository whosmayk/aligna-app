package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.HeroCard
import com.aligna.health.presentation.vm.LiveSessionViewModel
import com.aligna.health.presentation.vm.SummaryViewModel
import kotlinx.coroutines.launch

@Composable
fun LiveSessionScreen(
    exerciseId: String,
    onFinish: (reps: Int) -> Unit,
    onOpenCamera: () -> Unit,
    vm: LiveSessionViewModel = hiltViewModel()
) {
    val seg by vm.segundos.collectAsState()
    val reps by vm.reps.collectAsState()
    LaunchedEffect(Unit) { vm.iniciar() }
    DisposableEffect(Unit) { onDispose { vm.detener() } }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Landscape: métricas a la izquierda, acciones a la derecha.
        BoxWithConstraints(Modifier.weight(1f)) {
            val landscape = maxWidth > maxHeight
            if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroCard(Modifier.weight(1f)) {
                        Text("Sesión manual", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(exerciseId, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            String.format("%02d:%02d", seg / 60, seg % 60),
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                    RepCard(reps = reps, onAdd = { vm.sumarRep() }, onSub = { vm.quitarRep() }, modifier = Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroCard {
                        Text("Sesión manual", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(exerciseId, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            String.format("%02d:%02d", seg / 60, seg % 60),
                            style = MaterialTheme.typography.displayMedium
                        )
                        Text("Video + timer (la IA con cámara está en el botón de abajo).", style = MaterialTheme.typography.bodySmall)
                    }
                    RepCard(reps = reps, onAdd = { vm.sumarRep() }, onSub = { vm.quitarRep() })
                }
            }
        }
        Button(onClick = onOpenCamera, modifier = Modifier.fillMaxWidth()) {
            Text("Usar cámara + IA")
        }
        OutlinedButton(onClick = { onFinish(reps) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_finish))
        }
    }
}

@Composable
private fun RepCard(reps: Int, onAdd: () -> Unit, onSub: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("$reps", style = MaterialTheme.typography.displaySmall)
                Text("Reps correctas", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onSub) { Text("−1") }
                Button(onClick = onAdd) { Text("+1") }
            }
        }
    }
}

@Composable
fun SummaryScreen(
    exerciseId: String,
    reps: Int,
    onDone: () -> Unit,
    vm: SummaryViewModel = hiltViewModel()
) {
    var dolor by remember { mutableFloatStateOf(5f) }
    var guardado by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$reps", style = MaterialTheme.typography.displayMedium)
                Text("repeticiones correctas · $exerciseId", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("${stringResource(R.string.summary_pain)}: ${dolor.toInt()}/10")
                Spacer(Modifier.height(8.dp))
                Slider(value = dolor, onValueChange = { dolor = it }, valueRange = 1f..10f, steps = 8)
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = {
                scope.launch {
                    vm.guardar(exerciseId, reps, reps, dolor.toInt())
                    guardado = true
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !guardado
        ) { Text(if (guardado) "Guardado ✓" else stringResource(R.string.action_save)) }
    }
}
