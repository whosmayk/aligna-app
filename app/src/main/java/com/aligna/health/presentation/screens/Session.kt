package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.HeroCard
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.DetailViewModel
import com.aligna.health.presentation.vm.LiveSessionViewModel
import com.aligna.health.presentation.vm.SummaryViewModel
import kotlinx.coroutines.launch

@Composable
fun LiveSessionScreen(
    exerciseId: String,
    onFinish: (reps: Int) -> Unit,
    onOpenCamera: () -> Unit,
    vm: LiveSessionViewModel = hiltViewModel(),
    detailVm: DetailViewModel = hiltViewModel()
) {
    val seg by vm.segundos.collectAsState()
    val reps by vm.reps.collectAsState()
    val restLeft by vm.restLeft.collectAsState()
    val restDefault by vm.restDefault.collectAsState()
    val ejercicio by detailVm.ejercicio(exerciseId).collectAsState(initial = null)
    val displayName = ejercicio?.nombre ?: exerciseId
    LaunchedEffect(Unit) { vm.iniciar() }
    DisposableEffect(Unit) { onDispose { vm.detener() } }

    val resting = restLeft != null
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Landscape: métricas a la izquierda, acciones a la derecha.
        BoxWithConstraints(Modifier.weight(1f)) {
            val landscape = maxWidth > maxHeight
            if (resting) {
                RestCountdownCard(
                    restLeft = restLeft ?: 0,
                    restTotal = restDefault,
                    onAdd30 = { vm.addRestTime() },
                    onSkip = { vm.skipRest() },
                    onFinish = { onFinish(reps) },
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            } else if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroCard(Modifier.weight(1f)) {
                        Text(stringResource(R.string.session_manual), style = MaterialTheme.typography.labelLarge, color = alignaTokens.accentLabel)
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            String.format("%02d:%02d", seg / 60, seg % 60),
                            style = MaterialTheme.typography.displayLarge
                        )
                    }
                    RepCard(reps = reps, onAdd = { vm.sumarRep() }, onSub = { vm.quitarRep() }, modifier = Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroCard {
                        Text(stringResource(R.string.session_manual), style = MaterialTheme.typography.labelLarge, color = alignaTokens.accentLabel)
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            String.format("%02d:%02d", seg / 60, seg % 60),
                            style = MaterialTheme.typography.displayLarge
                        )
                        Text(stringResource(R.string.session_manual_hint), style = MaterialTheme.typography.bodySmall)
                    }
                    RepCard(reps = reps, onAdd = { vm.sumarRep() }, onSub = { vm.quitarRep() })
                }
            }
        }
        if (!resting) {
            Button(onClick = onOpenCamera, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.session_camera_ai))
            }
            Button(
                onClick = { vm.startRest(restDefault) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.session_rest)) }
            OutlinedButton(onClick = { onFinish(reps) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_finish))
            }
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
                Text("$reps", style = MaterialTheme.typography.displayLarge)
                Text(stringResource(R.string.session_reps_ok), style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onSub, enabled = reps > 0) { Text("−1") }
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
    vm: SummaryViewModel = hiltViewModel(),
    detailVm: DetailViewModel = hiltViewModel()
) {
    var dolor by remember { mutableFloatStateOf(5f) }
    var guardado by remember { mutableStateOf(false) }
    val ejercicio by detailVm.ejercicio(exerciseId).collectAsState(initial = null)
    val displayName = ejercicio?.nombre ?: exerciseId
    val scope = rememberCoroutineScope()
    fun save() {
        scope.launch {
            vm.guardar(exerciseId, reps, reps, dolor.toInt())
            guardado = true
            onDone()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: resultado izq. + dolor/guardar der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.headlineMedium)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$reps", style = MaterialTheme.typography.displayLarge)
                            Text(stringResource(R.string.summary_reps, reps, displayName), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Spacer(Modifier.height(40.dp))
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Text("${stringResource(R.string.summary_pain)}: ${dolor.toInt()}/10")
                            Spacer(Modifier.height(8.dp))
                            Slider(value = dolor, onValueChange = { dolor = it }, valueRange = 1f..10f, steps = 8)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = ::save, modifier = Modifier.fillMaxWidth(), enabled = !guardado) {
                        Text(if (guardado) stringResource(R.string.saved_ok) else stringResource(R.string.action_save))
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.headlineMedium)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$reps", style = MaterialTheme.typography.displayLarge)
                        Text(stringResource(R.string.summary_reps, reps, displayName), style = MaterialTheme.typography.bodyMedium)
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
                    onClick = ::save,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardado
                ) { Text(if (guardado) stringResource(R.string.saved_ok) else stringResource(R.string.action_save)) }
            }
        }
    }
}
