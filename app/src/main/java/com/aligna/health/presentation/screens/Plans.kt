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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.domain.model.Plan
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.components.SectionLabel
import com.aligna.health.presentation.components.SegmentedControl
import com.aligna.health.presentation.theme.alignaTokens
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
    val activo = planes.firstOrNull()
    var sel by remember { mutableStateOf(emptySet<String>()) }
    var dias by remember { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(activo?.id, activo?.ejercicioIds, activo?.diasSemana) {
        sel = activo?.ejercicioIds?.toSet() ?: emptySet()
        dias = activo?.diasSemana?.toSet() ?: emptySet()
    }
    var justSaved by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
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

    fun savePlan() {
        vm.guardarPlan("Mi plan semanal", sel.toList(), dias.toList()) { ok ->
            justSaved = ok
            saveFailed = !ok
            if (ok) { sel = emptySet(); dias = emptySet() }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: plan izq. + recordatorio der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlansHeader(planes)
                    ActivePlanSummary(activo, todos)
                    ExercisesCard(todos, sel, onToggle = { id, on ->
                        justSaved = false; saveFailed = false
                        sel = if (on) sel + id else sel - id
                    })
                    DaysCard(
                        dias = dias,
                        onToggleDay = { d -> justSaved = false; saveFailed = false; dias = if (d in dias) dias - d else dias + d },
                        onSave = ::savePlan,
                        saveEnabled = sel.isNotEmpty() && dias.isNotEmpty(),
                        justSaved = justSaved,
                        saveFailed = saveFailed,
                        canEdit = activo != null,
                        missingSelection = sel.isEmpty() || dias.isEmpty()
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
                ActivePlanSummary(activo, todos)
                ExercisesCard(todos, sel, onToggle = { id, on ->
                        justSaved = false; saveFailed = false
                    sel = if (on) sel + id else sel - id
                })
                DaysCard(
                    dias = dias,
                    onToggleDay = { d -> justSaved = false; saveFailed = false; dias = if (d in dias) dias - d else dias + d },
                    saveEnabled = sel.isNotEmpty() && dias.isNotEmpty(),
                    justSaved = justSaved,
                    onSave = ::savePlan,
                    saveFailed = saveFailed,
                    canEdit = activo != null,
                    missingSelection = sel.isEmpty() || dias.isEmpty()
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
    ScreenHeader(
        title = stringResource(R.string.plans_title),
        subtitle = stringResource(
            R.string.plan_active,
            planes.firstOrNull()?.nombre ?: stringResource(R.string.plan_none)
        )
    )
}

@Composable
private fun ActivePlanSummary(plan: Plan?, ejercicios: List<Ejercicio>) {
    val labels = remember { dayLabels() }
    GlassCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(stringResource(if (plan == null) R.string.plan_no_active_title else R.string.plan_active_title))
            if (plan == null) {
                Text(stringResource(R.string.plan_no_active_body), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(plan.nombre, style = MaterialTheme.typography.titleLarge)
                Text(
                    labels.filter { (_, day) -> day in plan.diasSemana }.joinToString(" · ") { it.first }
                        .ifBlank { stringResource(R.string.plan_no_days) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = alignaTokens.neon
                )
                HorizontalDivider(color = alignaTokens.glassBorder)
                SectionLabel(stringResource(R.string.plan_exercises))
                val nombres = plan.ejercicioIds.mapNotNull { id -> ejercicios.firstOrNull { it.id == id }?.nombre }
                if (nombres.isEmpty()) {
                    Text(stringResource(R.string.plan_no_exercises), style = MaterialTheme.typography.bodyMedium)
                } else {
                    nombres.forEach { nombre -> Text("•  $nombre", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@Composable
private fun ExercisesCard(todos: List<Ejercicio>, sel: Set<String>, onToggle: (String, Boolean) -> Unit) {
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.plan_exercises))
            todos.forEach { e ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        e.nombre,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(vertical = 10.dp)
                    )
                    Checkbox(
                        checked = e.id in sel,
                        onCheckedChange = { onToggle(e.id, it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = tokens.neon,
                            checkmarkColor = tokens.onNeon
                        )
                    )
                }
                if (e != todos.last()) HorizontalDivider(color = tokens.glassBorder)
            }
        }
    }
}

@Composable
private fun DaysCard(
    dias: Set<Int>, onToggleDay: (Int) -> Unit, onSave: () -> Unit,
    saveEnabled: Boolean, justSaved: Boolean, saveFailed: Boolean,
    canEdit: Boolean, missingSelection: Boolean
) {
    val tokens = alignaTokens
    val labels = remember { dayLabels() }
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.plan_days))
            Text(
                stringResource(if (canEdit) R.string.plan_edit_hint else R.string.plan_create_hint),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.dim
            )
            SegmentedControl(
                options = labels.map { it.first },
                selected = dias.map { it - 1 }.toSet(),
                onToggle = { i -> onToggleDay(i + 1) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            AlignaButton(
                text = stringResource(if (canEdit) R.string.plan_save_changes else R.string.plan_save),
                onClick = onSave,
                enabled = saveEnabled
            )
            if (!saveEnabled && missingSelection) {
                Text(stringResource(R.string.plan_selection_required), color = tokens.warn, style = MaterialTheme.typography.bodySmall)
            }
            if (justSaved) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.plan_saved),
                    color = tokens.ok,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (saveFailed) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.plan_save_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.reminder_title))
            if (!notifGranted) {
                Text(
                    stringResource(R.string.reminder_rationale),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.dim
                )
                Spacer(Modifier.height(8.dp))
                AlignaButton(text = stringResource(R.string.cam_grant), onClick = onGrant)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.reminder_enable_at, hour.toInt()),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Switch(
                    checked = reminderOn,
                    enabled = notifGranted,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tokens.onNeon,
                        checkedTrackColor = tokens.neon
                    )
                )
            }
            Slider(
                value = hour,
                onValueChange = onHour,
                valueRange = 6f..22f,
                steps = 15,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.neon,
                    activeTrackColor = tokens.neon,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
