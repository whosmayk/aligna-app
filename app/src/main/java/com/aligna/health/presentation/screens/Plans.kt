package com.aligna.health.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.domain.model.Plan
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.vm.PlansViewModel

/** Días cortos localizados según el idioma de la app (Dom..Sáb / Sun..Sat / Dom..Sáb). */
private fun dayLabels(): List<Pair<String, Int>> {
    val short = java.text.DateFormatSymbols.getInstance().shortWeekdays
    return (1..7).map { d -> short[d].replaceFirstChar { it.uppercase() } to d }
}

@Composable
fun PlansScreen(vm: PlansViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val todos by vm.todos.collectAsState()
    val planes by vm.planes.collectAsState()
    val reminderOn by vm.reminderOn.collectAsState()
    val reminderHour by vm.reminderHour.collectAsState()
    var sel by remember { mutableStateOf(setOf<String>()) }
    var dias by remember { mutableStateOf(setOf<Int>()) }
    var justSaved by remember { mutableStateOf(false) }
    var hour by remember(reminderHour) { mutableFloatStateOf(reminderHour.toFloat()) }

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted) vm.setReminder(true, hour.toInt())
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: plan izq. + recordatorio der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlansHeader(planes)
                    ExercisesCard(todos, sel, onToggle = { id, on ->
                        justSaved = false
                        sel = if (on) sel + id else sel - id
                    })
                    DaysCard(
                        dias = dias,
                        onToggleDay = { d -> justSaved = false; dias = if (d in dias) dias - d else dias + d },
                        onSave = {
                            vm.guardarPlan("Mi plan semanal", sel.toList(), dias.toList())
                            sel = emptySet()
                            dias = emptySet()
                            justSaved = true
                        },
                        saveEnabled = sel.isNotEmpty() && dias.isNotEmpty(),
                        justSaved = justSaved
                    )
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ReminderCard(
                        reminderOn = reminderOn,
                        hour = hour,
                        onHour = {
                            hour = it
                            if (reminderOn) vm.setReminder(true, it.toInt())
                        },
                        notifGranted = notifGranted,
                        onGrant = {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onToggle = { vm.setReminder(it, hour.toInt()) }
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PlansHeader(planes)
                ExercisesCard(todos, sel, onToggle = { id, on ->
                    justSaved = false
                    sel = if (on) sel + id else sel - id
                })
                DaysCard(
                    dias = dias,
                    onToggleDay = { d -> justSaved = false; dias = if (d in dias) dias - d else dias + d },
                    onSave = {
                        vm.guardarPlan("Mi plan semanal", sel.toList(), dias.toList())
                        sel = emptySet()
                        dias = emptySet()
                        justSaved = true
                    },
                    saveEnabled = sel.isNotEmpty() && dias.isNotEmpty(),
                    justSaved = justSaved
                )
                ReminderCard(
                    reminderOn = reminderOn,
                    hour = hour,
                    onHour = {
                        hour = it
                        if (reminderOn) vm.setReminder(true, it.toInt())
                    },
                    notifGranted = notifGranted,
                    onGrant = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onToggle = { vm.setReminder(it, hour.toInt()) }
                )
            }
        }
    }
}

@Composable
private fun PlansHeader(planes: List<Plan>) {
    Column {
        Text(stringResource(R.string.plans_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.plan_active, planes.firstOrNull()?.nombre ?: stringResource(R.string.plan_none)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExercisesCard(todos: List<Ejercicio>, sel: Set<String>, onToggle: (String, Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.plan_exercises))
            todos.forEach { e ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(e.nombre, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                    Checkbox(checked = e.id in sel, onCheckedChange = { onToggle(e.id, it) })
                }
                if (e != todos.last()) HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaysCard(dias: Set<Int>, onToggleDay: (Int) -> Unit, onSave: () -> Unit, saveEnabled: Boolean, justSaved: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.plan_days))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dayLabels().forEach { (label, d) ->
                    FilterChip(selected = d in dias, onClick = { onToggleDay(d) }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth(), enabled = saveEnabled) {
                Text(stringResource(R.string.plan_save))
            }
            if (justSaved) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.plan_saved),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ReminderCard(
    reminderOn: Boolean,
    hour: Float,
    onHour: (Float) -> Unit,
    notifGranted: Boolean,
    onGrant: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.reminder_title))
            if (!notifGranted) {
                Text(
                    stringResource(R.string.reminder_rationale),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onGrant, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cam_grant))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.reminder_enable_at, hour.toInt()), modifier = Modifier.padding(vertical = 12.dp))
                Switch(checked = reminderOn, enabled = notifGranted, onCheckedChange = onToggle)
            }
            Slider(value = hour, onValueChange = onHour, valueRange = 6f..22f, steps = 15)
        }
    }
}
