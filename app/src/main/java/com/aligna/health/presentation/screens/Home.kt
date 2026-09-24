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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ListRow
import com.aligna.health.presentation.components.MetricTile
import com.aligna.health.presentation.components.NeonBadge
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.components.SectionLabel
import com.aligna.health.presentation.components.ZoneArt
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.HomeViewModel

@Composable
fun HomeScreen(
    onOpenDetail: (String) -> Unit,
    vm: HomeViewModel = hiltViewModel()
) {
    val plan by vm.planHoy.collectAsState()
    val racha by vm.racha.collectAsState()
    val modo by vm.modo.collectAsState()
    val modeLabel = stringResource(
        if (modo == "REHABILITACION") R.string.mode_rehab else R.string.mode_training
    )

    val hasPlan = plan.isNotEmpty()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: cabecera+héroe+tiles izq. scrolleable + plan der. scrolleable.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ScreenHeader(title = modeLabel, subtitle = stringResource(R.string.app_tagline))
                    if (hasPlan) {
                        ContinueHero(count = plan.size, onContinue = { plan.firstOrNull()?.let { onOpenDetail(it.id) } })
                        TilesRow(racha = racha, count = plan.size)
                    } else {
                        HeroContent(modeLabel = modeLabel, racha = racha)
                    }
                    Text(
                        stringResource(R.string.footer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = alignaTokens.dim
                    )
                }
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { SectionLabel(stringResource(R.string.home_plan_today)) }
                    planContent(plan, onOpenDetail)
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
            ) {
                item { ScreenHeader(title = modeLabel, subtitle = stringResource(R.string.app_tagline)) }
                if (hasPlan) {
                    item { ContinueHero(count = plan.size, onContinue = { plan.firstOrNull()?.let { onOpenDetail(it.id) } }) }
                    item { TilesRow(racha = racha, count = plan.size) }
                } else {
                    item { HeroContent(modeLabel = modeLabel, racha = racha) }
                }
                item { SectionLabel(stringResource(R.string.home_plan_today)) }
                planContent(plan, onOpenDetail)
                item {
                    Text(
                        stringResource(R.string.footer_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = alignaTokens.dim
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
            GlassCard {
                Text(
                    stringResource(R.string.empty_plan_today),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
        item { HowItWorksCard() }
    } else {
        items(plan, key = { it.id }) { e ->
            ListRow(
                title = e.nombre,
                subtitle = stringResource(R.string.level_n, e.nivel) + " · " + e.zonaCuerpo,
                onClick = { onOpenDetail(e.id) },
                leading = { ZoneArt(e.zonaCuerpo, modifier = Modifier.size(52.dp)) },
                trailing = {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = alignaTokens.neon,
                        modifier = Modifier.size(28.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun HowItWorksCard() {
    GlassCard {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(stringResource(R.string.home_how_title))
            Text(stringResource(R.string.home_how_1), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_how_2), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_how_3), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.onboarding_camera_tip),
                style = MaterialTheme.typography.bodySmall,
                color = alignaTokens.neon
            )
        }
    }
}

@Composable
private fun HeroContent(modeLabel: String, racha: Int) {
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            NeonBadge(modeLabel)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$racha", style = MaterialTheme.typography.displayLarge, color = tokens.neon)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.racha_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.dim,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            Text(
                stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.dim
            )
        }
    }
}

/** Héroe "Continuar plan": número display + CTA neón; la racha vive en los tiles. */
@Composable
private fun ContinueHero(count: Int, onContinue: () -> Unit) {
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$count", style = MaterialTheme.typography.displayLarge, color = tokens.neon)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.home_plan_today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.dim,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            AlignaButton(text = stringResource(R.string.home_continue_plan), onClick = onContinue)
        }
    }
}

/** Tiles atléticos: racha + ejercicios de hoy. */
@Composable
private fun TilesRow(racha: Int, count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricTile(
            value = "$racha",
            label = stringResource(R.string.racha_label),
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            value = "$count",
            label = stringResource(R.string.home_plan_today),
            modifier = Modifier.weight(1f)
        )
    }
}
