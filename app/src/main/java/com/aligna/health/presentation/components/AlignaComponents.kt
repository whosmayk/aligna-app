package com.aligna.health.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.aligna.health.presentation.theme.AlignaGreen
import com.aligna.health.presentation.theme.AlignaGreenDark
import com.aligna.health.presentation.theme.AlignaHeroDark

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
