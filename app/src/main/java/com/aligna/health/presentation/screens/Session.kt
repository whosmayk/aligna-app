package com.aligna.health.presentation.screens

import com.aligna.health.presentation.animation.ExerciseDemo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ProgressRing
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
    onRequestExit: () -> Unit,
    routineProgress: Pair<Int, Int>? = null,
    vm: LiveSessionViewModel = hiltViewModel(),
    detailVm: DetailViewModel = hiltViewModel()
) {
    BackHandler(onBack = onRequestExit)
    val seg by vm.segundos.collectAsState()
    val reps by vm.reps.collectAsState()
    val restLeft by vm.restLeft.collectAsState()
    val restTotal by vm.restTotal.collectAsState()
    val restDefault by vm.restDefault.collectAsState()
    val ejercicio by detailVm.ejercicio(exerciseId).collectAsState(initial = null)
    val displayName = ejercicio?.nombre ?: exerciseId
    val tokens = alignaTokens
    var showCameraPrep by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.iniciar() }
    DisposableEffect(Unit) { onDispose { vm.detener() } }

    val resting = restLeft != null
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        routineProgress?.let { (index, total) ->
            Text(
                stringResource(R.string.routine_progress, index, total),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.neon
            )
        }
        // Landscape: métricas a la izquierda, acciones a la derecha.
        BoxWithConstraints(Modifier.weight(1f)) {
            val landscape = this.maxWidth > this.maxHeight
            if (resting) {
                RestCountdownCard(
                    restLeft = restLeft ?: 0,
                    restTotal = restTotal,
                    onAdd30 = { vm.addRestTime() },
                    onSkip = { vm.skipRest() },
                    onFinish = { onFinish(reps) },
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            } else if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExerciseDemo(exerciseId, displayName, modifier = Modifier.weight(1f).fillMaxHeight())
                    TimerHero(
                        seg = seg,
                        displayName = displayName,
                        hint = null,
                        modifier = Modifier.weight(1f)
                    )
                    RepCard(reps = reps, onAdd = { vm.sumarRep() }, onSub = { vm.quitarRep() }, modifier = Modifier.weight(1f))
                }
            } else {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExerciseDemo(exerciseId, displayName, modifier = Modifier.fillMaxWidth().height(220.dp))
                    TimerHero(
                        seg = seg,
                        displayName = displayName,
                        hint = stringResource(R.string.session_manual_hint)
                    )
                    RepCard(reps = reps, onAdd = { vm.sumarRep() }, onSub = { vm.quitarRep() })
                }
            }
        }
        if (!resting) {
            AlignaButton(
                text = stringResource(R.string.session_camera_ai),
                onClick = { showCameraPrep = true }
            )
            AlignaButton(
                text = stringResource(R.string.session_rest),
                onClick = { vm.startRest(restDefault) },
                style = AlignaButtonStyle.Ghost
            )
            AlignaButton(
                text = stringResource(R.string.action_finish),
                onClick = { onFinish(reps) },
                style = AlignaButtonStyle.Text
            )
        }
    }
    if (showCameraPrep) {
        AlertDialog(
            onDismissRequest = { showCameraPrep = false },
            title = { Text(stringResource(R.string.cam_prep_title)) },
            text = { Text(stringResource(R.string.cam_prep_body)) },
            confirmButton = {
                TextButton(onClick = { showCameraPrep = false; onOpenCamera() }) {
                    Text(stringResource(R.string.cam_prep_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraPrep = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TimerHero(seg: Int, displayName: String, hint: String?, modifier: Modifier = Modifier) {
    val tokens = alignaTokens
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(R.string.session_manual),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.neon
            )
            Text(displayName, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                String.format(java.util.Locale.getDefault(), "%02d:%02d", seg / 60, seg % 60),
                style = MaterialTheme.typography.displayLarge,
                color = tokens.neon
            )
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.dim
                )
            }
        }
    }
}

@Composable
private fun RepCard(reps: Int, onAdd: () -> Unit, onSub: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = alignaTokens
    val addLabel = stringResource(R.string.session_rep_add)
    val removeLabel = stringResource(R.string.session_rep_remove)
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("$reps", style = MaterialTheme.typography.displayLarge, color = tokens.neon)
                Text(
                    stringResource(R.string.session_reps_ok),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.dim
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onSub,
                    enabled = reps > 0,
                    modifier = Modifier.semantics { contentDescription = removeLabel },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) { Text("−1") }
                Button(
                    onClick = onAdd,
                    modifier = Modifier.semantics { contentDescription = addLabel },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.neon,
                        contentColor = tokens.onNeon
                    )
                ) { Text("+1") }
            }
        }
    }
}

@Composable
fun SummaryScreen(
    exerciseId: String,
    reps: Int,
    onDone: () -> Unit,
    routineProgress: Pair<Int, Int>? = null,
    vm: SummaryViewModel = hiltViewModel(),
    detailVm: DetailViewModel = hiltViewModel()
) {
    var dolor by remember { mutableFloatStateOf(5f) }
    var guardado by remember { mutableStateOf(false) }
    val ejercicio by detailVm.ejercicio(exerciseId).collectAsState(initial = null)
    val displayName = ejercicio?.nombre ?: exerciseId
    val tokens = alignaTokens
    val scope = rememberCoroutineScope()
    fun save() {
        scope.launch {
            vm.guardar(exerciseId, reps, reps, dolor.toInt())
            guardado = true
            onDone()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: resultado izq. + dolor/guardar der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.headlineLarge)
                    routineProgress?.let { Text(stringResource(R.string.routine_progress, it.first, it.second), color = tokens.neon) }
                    GlassCard {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$reps", style = MaterialTheme.typography.displayLarge, color = tokens.neon)
                            Text(
                                stringResource(R.string.summary_reps, reps, displayName),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.dim
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Spacer(Modifier.height(52.dp))
                    PainCard(dolor = dolor, onDolor = { dolor = it })
                    Spacer(Modifier.weight(1f))
                    AlignaButton(
                        text = if (guardado) stringResource(R.string.saved_ok) else stringResource(R.string.action_save),
                        onClick = ::save,
                        enabled = !guardado
                    )
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.headlineLarge)
                routineProgress?.let { Text(stringResource(R.string.routine_progress, it.first, it.second), color = tokens.neon) }
                GlassCard {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("$reps", style = MaterialTheme.typography.displayLarge, color = tokens.neon)
                        Text(
                            stringResource(R.string.summary_reps, reps, displayName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.dim
                        )
                    }
                }
                PainCard(dolor = dolor, onDolor = { dolor = it })
                Spacer(Modifier.weight(1f))
                AlignaButton(
                    text = if (guardado) stringResource(R.string.saved_ok) else stringResource(R.string.action_save),
                    onClick = ::save,
                    enabled = !guardado
                )
            }
        }
    }
}

@Composable
private fun PainCard(dolor: Float, onDolor: (Float) -> Unit) {
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "${dolor.toInt()}",
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.neon
                )
                Text(
                    "/10 ${stringResource(R.string.summary_pain)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.dim,
                    modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Slider(
                value = dolor,
                onValueChange = onDolor,
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.neon,
                    activeTrackColor = tokens.neon,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
