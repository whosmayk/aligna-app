package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.EmptyState
import com.aligna.health.presentation.components.HeroCard
import com.aligna.health.presentation.components.LevelChip
import com.aligna.health.presentation.components.ModeBadge
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.vm.HomeViewModel

@Composable
fun HomeScreen(
    onOpenLibrary: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDetail: (String) -> Unit,
    vm: HomeViewModel = hiltViewModel()
) {
    val plan by vm.planHoy.collectAsState()
    val racha by vm.racha.collectAsState()
    val modo by vm.modo.collectAsState()

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            HeroCard {
                Text(
                    if (modo == "REHABILITACION") "Rehabilitación" else "Entrenamiento",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$racha", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.racha_label),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        }
        item { SectionTitle(stringResource(R.string.home_plan_today)) }
        if (plan.isEmpty()) {
            item {
                EmptyState(stringResource(R.string.empty_plan))
            }
        } else {
            items(plan) { e ->
                Card(onClick = { onOpenDetail(e.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.nombre, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ModeBadge(e.modo)
                                LevelChip(e.nivel)
                            }
                        }
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item {
            Button(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_open_library))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeAction(
                    onClick = onOpenHistory,
                    icon = Icons.Filled.Refresh,
                    label = stringResource(R.string.tab_history),
                    modifier = Modifier.weight(1f)
                )
                HomeAction(
                    onClick = onOpenPlans,
                    icon = Icons.Filled.DateRange,
                    label = stringResource(R.string.tab_plans),
                    modifier = Modifier.weight(1f)
                )
                HomeAction(
                    onClick = onOpenSettings,
                    icon = Icons.Filled.Settings,
                    label = stringResource(R.string.tab_settings),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Text(
                stringResource(R.string.footer_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeAction(
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(onClick = onClick, modifier = modifier) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
    }
}
