package com.aligna.health.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aligna.health.R
import com.aligna.health.domain.model.Modo
import com.aligna.health.presentation.theme.AlignaAmber
import com.aligna.health.presentation.theme.AlignaGreen
import com.aligna.health.presentation.theme.AlignaGreenDark
import com.aligna.health.presentation.theme.AlignaHeroDark
import com.aligna.health.presentation.theme.AlignaLime

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(vertical = 4.dp))
}

@Composable
fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.displaySmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ModeBadge(modo: Modo, modifier: Modifier = Modifier) {
    val (bg, fg) = if (modo == Modo.REHABILITACION) {
        Color(0xFFD6E9FF) to Color(0xFF174A7C)
    } else {
        Color(0xFFFFE3C2) to Color(0xFF8A4B12)
    }
    Surface(
        modifier = modifier,
        color = bg,
        contentColor = fg,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            stringResource(if (modo == Modo.REHABILITACION) R.string.mode_short_rehab else R.string.mode_short_training),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LevelChip(nivel: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(stringResource(R.string.level_n, nivel), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

private val ZoneGradients = listOf(
    AlignaGreen to AlignaGreenDark,
    Color(0xFF1F7A5C) to Color(0xFF0B3B30),
    Color(0xFF2E7D6F) to Color(0xFF123B33),
    AlignaGreenDark to AlignaHeroDark
)

/** Miniatura por zona: letra sobre degradado (sin imágenes de red, offline-first). */
@Composable
fun ZoneArt(zona: String, modifier: Modifier = Modifier, big: Boolean = false) {
    val (c1, c2) = ZoneGradients[kotlin.math.abs(zona.hashCode()) % ZoneGradients.size]
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            zona.take(1).uppercase(),
            style = if (big) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium,
            color = Color.White.copy(alpha = 0.92f),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AlignaHeroDark, contentColor = Color.White)
    ) {
        Column(Modifier.padding(20.dp), content = content)
    }
}
