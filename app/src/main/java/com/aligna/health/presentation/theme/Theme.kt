package com.aligna.health.presentation.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val AlignaGreen = Color(0xFF0B6E5D)
val AlignaGreenDark = Color(0xFF094539)
val AlignaHeroDark = Color(0xFF12211C)
val AlignaLime = Color(0xFF7ED491)
val AlignaAmber = Color(0xFFE8A33D)
val AlignaSand = Color(0xFFF6F4EC)
val AlignaInk = Color(0xFF14201C)
/** Salvia clara: acento del modo Rehabilitación (contraste AA verificado). */
val AlignaSage = Color(0xFF9CCB9E)
val AlignaSageLabel = Color(0xFFA9D3AC)

/**
 * Tema dual: el MODO elige la paleta (rehab = salvia calmada, training = lima
 * energética) y el TEMA de ajustes elige el tono (claro/oscuro). 4 combinaciones.
 */
private val RehabLight = lightColorScheme(
    primary = AlignaGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE9DD),
    onPrimaryContainer = AlignaGreenDark,
    secondary = Color(0xFF3A7D6B),
    tertiary = Color(0xFF5B8C5A),
    background = AlignaSand,
    surface = Color.White,
    onBackground = AlignaInk,
    onSurface = AlignaInk,
    surfaceVariant = Color(0xFFEAE7DB),
    error = Color(0xFFB3261E)
)

private val RehabDark = darkColorScheme(
    primary = AlignaSage,
    onPrimary = Color(0xFF0C1F16),
    primaryContainer = Color(0xFF1E3A2B),
    onPrimaryContainer = Color(0xFFCFE8D4),
    secondary = Color(0xFF8FC298),
    tertiary = Color(0xFF7BAF82),
    background = Color(0xFF101614),
    surface = Color(0xFF182019),
    onBackground = Color(0xFFE8EDE9),
    onSurface = Color(0xFFE8EDE9),
    surfaceVariant = Color(0xFF223028),
    error = Color(0xFFFFB4AB)
)

private val TrainLight = lightColorScheme(
    primary = AlignaGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EFC0),
    onPrimaryContainer = Color(0xFF24420F),
    secondary = Color(0xFF3A7D6B),
    tertiary = Color(0xFF6AA84F),
    background = AlignaSand,
    surface = Color.White,
    onBackground = AlignaInk,
    onSurface = AlignaInk,
    surfaceVariant = Color(0xFFEAE7DB),
    error = Color(0xFFB3261E)
)

private val TrainDark = darkColorScheme(
    primary = AlignaLime,
    onPrimary = AlignaGreenDark,
    primaryContainer = AlignaGreenDark,
    onPrimaryContainer = Color(0xFFCDE9DD),
    secondary = AlignaLime,
    tertiary = Color(0xFF9BD1A5),
    background = Color(0xFF0B0F0E),
    surface = Color(0xFF161D19),
    onBackground = Color(0xFFE8EDE9),
    onSurface = Color(0xFFE8EDE9),
    surfaceVariant = Color(0xFF223028),
    error = Color(0xFFFFB4AB)
)

/** Tokens por modo que no existen en ColorScheme (hero fijo oscuro, etiqueta acento). */
data class AlignaTokens(
    val heroSurface: Color,
    val heroContent: Color,
    val accentLabel: Color,
    val isTraining: Boolean
)

private val RehabTokens = AlignaTokens(
    heroSurface = Color(0xFF1A2B24),
    heroContent = Color(0xFFF2F6F1),
    accentLabel = AlignaSageLabel,
    isTraining = false
)

private val TrainTokens = AlignaTokens(
    heroSurface = Color(0xFF0B0F0E),
    heroContent = Color(0xFFE9F3EA),
    accentLabel = AlignaLime,
    isTraining = true
)

val LocalAlignaTokens = compositionLocalOf { RehabTokens }

/** Acceso a los tokens del modo actual. */
val alignaTokens: AlignaTokens
    @Composable
    get() = LocalAlignaTokens.current

private val AlignaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val AlignaTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.25).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    // Números grandes (timer, reps, racha) con ancho tabular para que no "salten".
    displayLarge = TextStyle(
        fontWeight = FontWeight.Bold, fontSize = 64.sp,
        fontFeatureSettings = "tnum", letterSpacing = (-1).sp
    ),
    displayMedium = TextStyle(
        fontWeight = FontWeight.Bold, fontSize = 44.sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold, fontSize = 32.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun AlignaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** "REHABILITACION" / "ENTRENAMIENTO" / null (pre-modo = marca rehab). */
    modo: String? = null,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val training = modo == "ENTRENAMIENTO"
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        training && darkTheme -> TrainDark
        training -> TrainLight
        darkTheme -> RehabDark
        else -> RehabLight
    }
    val tokens = if (training) TrainTokens else RehabTokens
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = scheme.primary.toArgb()
            // Iconos según la luminancia real del fondo (el modo puede imponer tono).
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                scheme.background.luminance() > 0.5f
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAlignaTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, shapes = AlignaShapes, typography = AlignaTypography, content = content)
    }
}
