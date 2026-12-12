package com.aligna.health.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.aligna.health.presentation.theme.alignaTokens

/**
 * Kit atlético compartido. Toda pantalla nueva usa estos componentes;
 * nada de botones/cards/chips Material sueltos inline.
 */

/** Tarjeta glass: superficie translúcida + borde 1dp, sin elevación. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = alignaTokens
    val shape = MaterialTheme.shapes.medium
    val border = BorderStroke(1.dp, tokens.glassBorder)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = tokens.glass,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            content = { content() }
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = tokens.glass,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            content = { content() }
        )
    }
}

enum class AlignaButtonStyle { Primary, Ghost, Text }

/** Botón atlético: primary = píldora neón; ghost = outline glass; text = neón plano. */
@Composable
fun AlignaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    style: AlignaButtonStyle = AlignaButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val tokens = alignaTokens
    val label: @Composable () -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = when (style) {
                    AlignaButtonStyle.Primary -> tokens.onNeon
                    else -> tokens.neon
                }
            )
        } else {
            Text(text.uppercase(), style = MaterialTheme.typography.labelLarge)
        }
    }
    val padding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
    when (style) {
        AlignaButtonStyle.Primary -> Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled && !loading,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.neon,
                contentColor = tokens.onNeon,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = tokens.dim
            ),
            contentPadding = padding,
            content = { label() }
        )
        AlignaButtonStyle.Ghost -> OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled && !loading,
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = padding,
            content = { label() }
        )
        AlignaButtonStyle.Text -> TextButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled && !loading,
            colors = ButtonDefaults.textButtonColors(contentColor = tokens.neon),
            contentPadding = padding,
            content = { label() }
        )
    }
}

/**
 * Control segmentado (single o multi según el set que se pase).
 * Sustituye a FilterChip y a los dropdowns de ajustes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = alignaTokens
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = tokens.glass,
        border = BorderStroke(1.dp, tokens.glassBorder)
    ) {
        FlowRow(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { i, label ->
                val on = i in selected
                Surface(
                    onClick = { onToggle(i) },
                    modifier = Modifier.semantics { this.selected = on },
                    shape = CircleShape,
                    color = if (on) tokens.neon else Color.Transparent,
                    contentColor = if (on) tokens.onNeon else tokens.dim
                ) {
                    Text(
                        label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/** Cabecera de pantalla: título display + subtítulo opcional. Va DENTRO del scroll. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = alignaTokens.dim,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/** Etiqueta de sección uppercase (sustituye a SectionTitle en pantallas nuevas). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = alignaTokens.dim,
        modifier = modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

/** Métrica grande: número neón + etiqueta. */
@Composable
fun MetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = alignaTokens.neon
) {
    GlassCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.displaySmall, color = accent)
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = alignaTokens.dim,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Insignia píldora con el neón del modo. */
@Composable
fun NeonBadge(text: String, modifier: Modifier = Modifier) {
    val tokens = alignaTokens
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = tokens.neonContainer,
        contentColor = tokens.onNeonContainer
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/** Anillo de progreso genérico (descanso, héroe de plan, HUD). */
@Composable
fun ProgressRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 216.dp,
    stroke: Dp = 12.dp,
    color: Color = alignaTokens.neon,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable () -> Unit = {}
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            drawArc(trackColor, -90f, 360f, false, style = Stroke(stroke.toPx(), cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, style = Stroke(stroke.toPx(), cap = StrokeCap.Round))
        }
        content()
    }
}

/** Fila glass con leading/trailing opcionales (listas de plan, hub de perfil...). */
@Composable
fun ListRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    GlassCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                Box(Modifier.padding(end = 12.dp)) { leading() }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = alignaTokens.dim,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (trailing != null) {
                Box(Modifier.padding(start = 12.dp)) { trailing() }
            }
        }
    }
}

/** Marca "A" neón (splash, auth, onboarding): caja sólida + letra en contraste AA. */
@Composable
fun BrandMark(boxSize: Dp = 88.dp, modifier: Modifier = Modifier) {
    val tokens = alignaTokens
    Box(
        modifier
            .size(boxSize)
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.neon),
        contentAlignment = Alignment.Center
    ) {
        Text("A", style = MaterialTheme.typography.displaySmall, color = tokens.onNeon)
    }
}

/** Colores de campo con foco neón. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun alignaFieldColors(): TextFieldColors {
    val tokens = alignaTokens
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.neon,
        focusedLabelColor = tokens.neon,
        cursorColor = tokens.neon
    )
}

/** Avatar circular que abre el hub de perfil. */
@Composable
fun AvatarButton(
    letter: String,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val tokens = alignaTokens
    Surface(
        onClick = onClick,
        modifier = modifier.size(size).semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = tokens.neonContainer,
        contentColor = tokens.onNeonContainer,
        border = BorderStroke(1.dp, tokens.glassBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(letter.take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
        }
    }
}
