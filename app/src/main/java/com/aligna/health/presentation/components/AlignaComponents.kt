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
import com.aligna.health.presentation.theme.alignaTokens

/** Oscurece un color multiplicando sus canales RGB (conserva el matiz del modo). */
private fun shade(c: Color, f: Float) = Color(
    red = (c.red * f).coerceIn(0f, 1f),
    green = (c.green * f).coerceIn(0f, 1f),
    blue = (c.blue * f).coerceIn(0f, 1f),
    alpha = c.alpha
)

/** Variantes de intensidad del tile por zona (conserva variedad entre zonas). */
private val ZoneShades = listOf(0.55f, 0.45f, 0.62f, 0.38f)

/** Miniatura por zona: letra sobre degradado (sin imágenes de red, offline-first). */
@Composable
fun ZoneArt(zona: String, modifier: Modifier = Modifier, big: Boolean = false) {
    val neon = alignaTokens.neon
    val f = ZoneShades[kotlin.math.abs(zona.hashCode()) % ZoneShades.size]
    val (c1, c2) = shade(neon, f) to shade(neon, f * 0.45f)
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
