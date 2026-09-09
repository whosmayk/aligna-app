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

private val DIAS = listOf("Dom" to 1, "Lun" to 2, "Mar" to 3, "Mié" to 4, "Jue" to 5, "Vie" to 6, "Sáb" to 7)

@Composable
fun PlansScreen(vm: PlansViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val todos by vm.todos.collectAsState()
    val planes by vm.planes.collectAsState()
    val reminderOn by vm.reminderOn.collectAsState()
    val reminderHour by vm.reminderHour.collectAsState()
    var sel by remember { mutableStateOf(setOf<String>()) }
    var dias by remember { mutableStateOf(setOf<Int>()) }
    var hour by remember { mutableFloatStateOf(reminderHour.toFloat()) }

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
                "Plan activo: ${planes.firstOrNull()?.nombre ?: "ninguno"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("Ejercicios del plan")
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
                    SectionTitle("Días de entrenamiento")
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DIAS.forEach { (label, d) ->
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
                    ) { Text("Guardar plan") }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("Recordatorio diario")
                    if (!notifGranted) {
                        Text(
                            "Concede el permiso de notificaciones para recibir tu recordatorio.",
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
                        ) { Text("Conceder permiso") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Activar (${hour.toInt()}:00)", modifier = Modifier.padding(vertical = 12.dp))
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
