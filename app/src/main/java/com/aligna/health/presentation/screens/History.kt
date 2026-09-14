package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Sesion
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: stats + lista lado a lado, cada lado scrolleable; no hay header fijo fuera del scroll.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineMedium)
                    StatCard("$total", stringResource(R.string.stat_sessions), Modifier.fillMaxWidth())
                    StatCard(
                        "$reps", stringResource(R.string.stat_reps), Modifier.fillMaxWidth(),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    StatCard(
                        "$semana", stringResource(R.string.stat_week), Modifier.fillMaxWidth(),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                if (sesiones.isEmpty()) {
                    Box(Modifier.weight(1f)) {
                        EmptyState(stringResource(R.string.empty_history))
                    }
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sesiones) { s -> SessionRow(s, fmt) }
                    }
                }
            }
        } else {
            // Portrait: stats dentro del mismo LazyColumn para que todo scrollee junto.
            LazyColumn(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineMedium)
                }
                item {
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
                }
                if (sesiones.isEmpty()) {
                    item { EmptyState(stringResource(R.string.empty_history)) }
                } else {
                    items(sesiones) { s -> SessionRow(s, fmt) }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: Sesion, fmt: SimpleDateFormat) {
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
            Column(horizontalAlignment = Alignment.End) {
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
