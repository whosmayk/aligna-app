package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.presentation.components.EmptyState
import com.aligna.health.presentation.components.HeroCard
import com.aligna.health.presentation.components.LevelChip
import com.aligna.health.presentation.components.ModeBadge
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.theme.AlignaLime
import com.aligna.health.presentation.vm.HomeViewModel

@Composable
fun HomeScreen(
    onOpenDetail: (String) -> Unit,
    vm: HomeViewModel = hiltViewModel()
) {
    val plan by vm.planHoy.collectAsState()
    val racha by vm.racha.collectAsState()
    val modo by vm.modo.collectAsState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: hero izq. scrolleable + plan/CTA der. scrolleable; no header fijo fuera del scroll.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    HeroContent(modo = modo, racha = racha)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.footer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { SectionTitle(stringResource(R.string.home_plan_today)) }
                    planContent(plan, onOpenDetail)
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                item { HeroContent(modo = modo, racha = racha) }
                item { SectionTitle(stringResource(R.string.home_plan_today)) }
                planContent(plan, onOpenDetail)
                item {
                    Text(
                        stringResource(R.string.footer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.planContent(
    plan: List<Ejercicio>,
    onOpenDetail: (String) -> Unit
) {
    if (plan.isEmpty()) {
        item {
            EmptyState(stringResource(R.string.empty_plan_today))
        }
        item {
            HowItWorksCard()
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
        item {
            Button(
                onClick = { plan.firstOrNull()?.let { onOpenDetail(it.id) } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.home_continue_plan))
            }
        }
    }
}

@Composable
private fun HowItWorksCard() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle(stringResource(R.string.home_how_title))
            Text(stringResource(R.string.home_how_1), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_how_2), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_how_3), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.onboarding_camera_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun HeroContent(modo: String?, racha: Int) {
    HeroCard {
        Text(
            stringResource(
                if (modo == "REHABILITACION") R.string.mode_rehab else R.string.mode_training
            ),
            style = MaterialTheme.typography.labelLarge,
            color = AlignaLime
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
