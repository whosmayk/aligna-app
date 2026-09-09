package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.EmptyState
import com.aligna.health.presentation.components.StatCard
import com.aligna.health.presentation.vm.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(vm: HistoryViewModel = hiltViewModel()) {
    val sesiones by vm.sesiones.collectAsState()
    val stats by vm.stats.collectAsState()
    val (total, reps, semana) = stats
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("$total", stringResource(R.string.stat_sessions), Modifier.weight(1f))
            StatCard(
                "$reps", stringResource(R.string.stat_reps), Modifier.weight(1f),
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer
            )
            StatCard(
                "$semana", stringResource(R.string.stat_week), Modifier.weight(1f),
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        if (sesiones.isEmpty()) {
            EmptyState(stringResource(R.string.empty_history))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sesiones) { s ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(s.ejercicioId, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    fmt.format(Date(s.fechaEpochMs)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                Text(
                                    stringResource(R.string.reps_fraction, s.repsCorrectas, s.repsTotales),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                s.dolorOuEsfuerzo?.let {
                                    Text(stringResource(R.string.pain_chip, it), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
