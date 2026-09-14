package com.aligna.health.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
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

    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.plans_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.plan_active, planes.firstOrNull()?.nombre ?: stringResource(R.string.plan_none)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle(stringResource(R.string.plan_exercises))
                    todos.forEach { e ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.nombre, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                            Checkbox(checked = e.id in sel, onCheckedChange = {
                                sel = if (it) sel + e.id else sel - e.id
                            })
                        }
                        if (e != todos.last()) HorizontalDivider()
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle(stringResource(R.string.plan_days))
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dayLabels().forEach { (label, d) ->
                            FilterChip(selected = d in dias, onClick = {
                                dias = if (d in dias) dias - d else dias + d
                            }, label = { Text(label) })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { vm.guardarPlan("Mi plan semanal", sel.toList(), dias.toList()) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = sel.isNotEmpty() && dias.isNotEmpty()
                    ) { Text(stringResource(R.string.plan_save)) }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle(stringResource(R.string.reminder_title))
                    if (!notifGranted) {
                        Text(
                            stringResource(R.string.reminder_rationale),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= 33) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.cam_grant)) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.reminder_enable_at, hour.toInt()), modifier = Modifier.padding(vertical = 12.dp))
                        Switch(
                            checked = reminderOn,
                            enabled = notifGranted,
                            onCheckedChange = { vm.setReminder(it, hour.toInt()) }
                        )
                    }
                    Slider(value = hour, onValueChange = {
                        hour = it
                        if (reminderOn) vm.setReminder(true, it.toInt())
                    }, valueRange = 6f..22f, steps = 15)
                }
            }
        }
    }
}
