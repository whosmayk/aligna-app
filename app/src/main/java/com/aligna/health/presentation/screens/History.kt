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
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.MetricTile
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(vm: HistoryViewModel = hiltViewModel()) {
    val sesiones by vm.sesiones.collectAsState()
    val stats by vm.stats.collectAsState()
    val (total, reps, semana) = stats
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val tokens = alignaTokens

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: stats izq. + lista der., cada lado scrolleable.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScreenHeader(title = stringResource(R.string.history_title))
                    MetricTile("$total", stringResource(R.string.stat_sessions), Modifier.fillMaxWidth())
                    MetricTile("$reps", stringResource(R.string.stat_reps), Modifier.fillMaxWidth())
                    MetricTile("$semana", stringResource(R.string.stat_week), Modifier.fillMaxWidth())
                }
                if (sesiones.isEmpty()) {
                    Box(Modifier.weight(1f)) {
                        GlassCard {
                            Text(
                                stringResource(R.string.empty_history),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(sesiones, key = { it.id }) { s -> SessionRow(s, fmt) }
                    }
                }
            }
        } else {
            // Portrait: stats dentro del mismo LazyColumn para que todo scrollee junto.
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
            ) {
                item { ScreenHeader(title = stringResource(R.string.history_title)) }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("$total", stringResource(R.string.stat_sessions), Modifier.weight(1f))
                        MetricTile("$reps", stringResource(R.string.stat_reps), Modifier.weight(1f))
                        MetricTile("$semana", stringResource(R.string.stat_week), Modifier.weight(1f))
                    }
                }
                if (sesiones.isEmpty()) {
                    item {
                        GlassCard {
                            Text(
                                stringResource(R.string.empty_history),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(sesiones, key = { it.id }) { s -> SessionRow(s, fmt) }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: Sesion, fmt: SimpleDateFormat) {
    val tokens = alignaTokens
    GlassCard {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(s.ejercicioId, style = MaterialTheme.typography.titleMedium)
                Text(
                    fmt.format(Date(s.fechaEpochMs)),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.dim
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(R.string.reps_fraction, s.repsCorrectas, s.repsTotales),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.neon
                )
                s.dolorOuEsfuerzo?.let {
                    Text(
                        stringResource(R.string.pain_chip, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.dim
                    )
                }
            }
        }
    }
}
