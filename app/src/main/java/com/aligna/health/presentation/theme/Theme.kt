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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.aligna.health.R

// ---- Verdes heredados (los usa ZoneArt, offline-first sin imágenes) ----
val AlignaGreen = Color(0xFF0B6E5D)
val AlignaGreenDark = Color(0xFF094539)
val AlignaHeroDark = Color(0xFF12211C)

// ---- Neón atlético por modo ----
/** Volt: neón del modo Entrenamiento. */
val AlignaVolt = Color(0xFFC6FF3D)
val AlignaVoltDeep = Color(0xFF4D7C0F)
val AlignaVoltPale = Color(0xFFD9F99D)
val AlignaVoltInk = Color(0xFF131A05)
/** Aqua: neón del modo Rehabilitación. */
val AlignaAqua = Color(0xFF5FF0D0)
val AlignaTealDeep = Color(0xFF0E7C6B)
val AlignaAquaPale = Color(0xFFB9F2E3)
val AlignaAquaInk = Color(0xFF04241D)

// Tinta base de cada tono.
private val InkDark = Color(0xFFEAF2EA)
private val InkLight = Color(0xFF131A14)

/**
 * Tema dual atlético: el MODO elige la paleta (rehab = aqua, training = volt)
 * y el TEMA de ajustes elige el tono (claro/oscuro). 4 combinaciones.
 * Todos los roles M3 se definen explícitos: nada de lavanda/rosa baseline.
 */
private val RehabDark = darkColorScheme(
    primary = AlignaAqua,
    onPrimary = AlignaAquaInk,
    primaryContainer = Color(0xFF0E2E27),
    onPrimaryContainer = Color(0xFFC4F5E6),
    inversePrimary = AlignaTealDeep,
    secondary = Color(0xFF7BD9C4),
    onSecondary = Color(0xFF06231C),
    secondaryContainer = Color(0xFF12342D),
    onSecondaryContainer = Color(0xFFC9F3E7),
    tertiary = Color(0xFF8FD6AE),
    onTertiary = Color(0xFF0A2417),
    tertiaryContainer = Color(0xFF16301F),
    onTertiaryContainer = Color(0xFFCBEED6),
    background = Color(0xFF0B1013),
    onBackground = InkDark,
    surface = Color(0xFF121A1E),
    onSurface = InkDark,
    surfaceVariant = Color(0xFF1B252B),
    onSurfaceVariant = Color(0xFF9FB3AE),
    inverseSurface = Color(0xFFE7F0EE),
    inverseOnSurface = Color(0xFF141B1E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5D1F1A),
    onErrorContainer = Color(0xFFFFDAD4),
    outline = Color(0xFF2B373D),
    outlineVariant = Color(0xFF222B30),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1A2329),
    surfaceDim = Color(0xFF0B1013),
    surfaceContainer = Color(0xFF151D22),
    surfaceContainerHigh = Color(0xFF1B242A),
    surfaceContainerHighest = Color(0xFF222D34),
    surfaceContainerLow = Color(0xFF0E1418),
    surfaceContainerLowest = Color(0xFF080C0F)
)

private val TrainDark = darkColorScheme(
    primary = AlignaVolt,
    onPrimary = Color(0xFF0A0D0B),
    primaryContainer = Color(0xFF1E2A0E),
    onPrimaryContainer = Color(0xFFE4FFB3),
    inversePrimary = AlignaVoltDeep,
    secondary = AlignaVolt,
    onSecondary = Color(0xFF0A0D0B),
    secondaryContainer = Color(0xFF232F10),
    onSecondaryContainer = Color(0xFFE4FFB3),
    tertiary = Color(0xFF9BE36D),
    onTertiary = Color(0xFF101F04),
    tertiaryContainer = Color(0xFF1C2E0D),
    onTertiaryContainer = Color(0xFFD8F5B0),
    background = Color(0xFF0A0D0B),
    onBackground = InkDark,
    surface = Color(0xFF121614),
    onSurface = InkDark,
    surfaceVariant = Color(0xFF1C2320),
    onSurfaceVariant = Color(0xFFA7B5AC),
    inverseSurface = Color(0xFFEAF2EA),
    inverseOnSurface = Color(0xFF141815),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5D1F1A),
    onErrorContainer = Color(0xFFFFDAD4),
    outline = Color(0xFF2E3833),
    outlineVariant = Color(0xFF222B27),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1A201C),
    surfaceDim = Color(0xFF0A0D0B),
    surfaceContainer = Color(0xFF151A16),
    surfaceContainerHigh = Color(0xFF1B211D),
    surfaceContainerHighest = Color(0xFF232B25),
    surfaceContainerLow = Color(0xFF0E120F),
    surfaceContainerLowest = Color(0xFF070908)
)

private val RehabLight = lightColorScheme(
    primary = AlignaTealDeep,
    onPrimary = Color.White,
    primaryContainer = AlignaAquaPale,
    onPrimaryContainer = Color(0xFF052E27),
    inversePrimary = AlignaAqua,
    secondary = Color(0xFF2E7D6E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE9DD),
    onSecondaryContainer = Color(0xFF07302A),
    tertiary = Color(0xFF2F7D4F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDEBCF),
    onTertiaryContainer = Color(0xFF0B2F18),
    background = Color(0xFFF2F7F6),
    onBackground = InkLight,
    surface = Color(0xFFFFFFFF),
    onSurface = InkLight,
    surfaceVariant = Color(0xFFE1E9E7),
    onSurfaceVariant = Color(0xFF3F4B47),
    inverseSurface = Color(0xFF1A2220),
    inverseOnSurface = Color(0xFFE9F1EF),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF6F7B77),
    outlineVariant = Color(0xFFBEC9C6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD8DFDD),
    surfaceContainer = Color(0xFFEBF1F0),
    surfaceContainerHigh = Color(0xFFE5EBEA),
    surfaceContainerHighest = Color(0xFFDFE6E4),
    surfaceContainerLow = Color(0xFFF1F6F5),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

private val TrainLight = lightColorScheme(
    primary = AlignaVoltDeep,
    onPrimary = Color.White,
    primaryContainer = AlignaVoltPale,
    onPrimaryContainer = Color(0xFF1A2E05),
    inversePrimary = AlignaVolt,
    secondary = Color(0xFF5A7A1A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F5BC),
    onSecondaryContainer = Color(0xFF1E3108),
    tertiary = Color(0xFF2F7D3A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC9EBC9),
    onTertiaryContainer = Color(0xFF0B2F14),
    background = Color(0xFFF6F9F2),
    onBackground = InkLight,
    surface = Color(0xFFFFFFFF),
    onSurface = InkLight,
    surfaceVariant = Color(0xFFE6EBDD),
    onSurfaceVariant = Color(0xFF44483C),
    inverseSurface = Color(0xFF1B201A),
    inverseOnSurface = Color(0xFFEFF4EC),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF75796C),
    outlineVariant = Color(0xFFC5C8B8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDBE0D3),
    surfaceContainer = Color(0xFFEEF2E8),
    surfaceContainerHigh = Color(0xFFE8EDE2),
    surfaceContainerHighest = Color(0xFFE2E7DB),
    surfaceContainerLow = Color(0xFFF4F8F0),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

/**
 * Tokens atléticos por modo×tono. `heroSurface/heroContent/accentLabel/isTraining`
 * se conservan por compatibilidad con pantallas aún no migradas.
 */
data class AlignaTokens(
    val heroSurface: Color,
    val heroContent: Color,
    val accentLabel: Color,
    val isTraining: Boolean,
    /** Neón del modo (texto/iconos/bordes sobre fondo). */
    val neon: Color,
    val onNeon: Color,
    val neonContainer: Color,
    val onNeonContainer: Color,
    /** Superficie translúcida para GlassCard + borde. */
    val glass: Color,
    val glassBorder: Color,
    /** Neón a baja alfa para glows/sombras. */
    val glow: Color,
    /** Texto secundario sobre el fondo. */
    val dim: Color,
    /** Feedback semántico de técnica (afinado neón, sigue siendo semántico). */
    val ok: Color,
    val warn: Color,
    val bad: Color,
    val isDark: Boolean
)

private val RehabDarkTokens = AlignaTokens(
    heroSurface = Color(0xFF0B1013),
    heroContent = Color(0xFFF0F7F4),
    accentLabel = AlignaAqua,
    isTraining = false,
    neon = AlignaAqua,
    onNeon = AlignaAquaInk,
    neonContainer = Color(0xFF0E2E27),
    onNeonContainer = Color(0xFFC4F5E6),
    glass = Color(0x14FFFFFF),
    glassBorder = Color(0x26FFFFFF),
    glow = Color(0x475FF0D0),
    dim = Color(0xFF9FB3AE),
    ok = Color(0xFF3DDC84),
    warn = Color(0xFFFFC53D),
    bad = Color(0xFFFF5C5C),
    isDark = true
)

private val TrainDarkTokens = AlignaTokens(
    heroSurface = Color(0xFF0A0D0B),
    heroContent = Color(0xFFF2F7EA),
    accentLabel = AlignaVolt,
    isTraining = true,
    neon = AlignaVolt,
    onNeon = Color(0xFF0A0D0B),
    neonContainer = Color(0xFF1E2A0E),
    onNeonContainer = Color(0xFFE4FFB3),
    glass = Color(0x14FFFFFF),
    glassBorder = Color(0x26FFFFFF),
    glow = Color(0x47C6FF3D),
    dim = Color(0xFFA7B5AC),
    ok = Color(0xFF3DDC84),
    warn = Color(0xFFFFC53D),
    bad = Color(0xFFFF5C5C),
    isDark = true
)

private val RehabLightTokens = AlignaTokens(
    heroSurface = Color(0xFF0B1013),
    heroContent = Color(0xFFF0F7F4),
    accentLabel = AlignaAqua,
    isTraining = false,
    neon = AlignaTealDeep,
    onNeon = Color.White,
    neonContainer = AlignaAquaPale,
    onNeonContainer = Color(0xFF052E27),
    glass = Color(0xB3FFFFFF),
    glassBorder = Color(0xFFE1E9E7),
    glow = Color(0x330E7C6B),
    dim = Color(0xFF3F4B47),
    ok = Color(0xFF1E8449),
    warn = Color(0xFF9A7B0A),
    bad = Color(0xFFB3261E),
    isDark = false
)

private val TrainLightTokens = AlignaTokens(
    heroSurface = Color(0xFF0A0D0B),
    heroContent = Color(0xFFF2F7EA),
    accentLabel = AlignaVolt,
    isTraining = true,
    neon = AlignaVoltDeep,
    onNeon = Color.White,
    neonContainer = AlignaVoltPale,
    onNeonContainer = Color(0xFF1A2E05),
    glass = Color(0xB3FFFFFF),
    glassBorder = Color(0xFFE6EBDD),
    glow = Color(0x334D7C0F),
    dim = Color(0xFF44483C),
    ok = Color(0xFF1E8449),
    warn = Color(0xFF9A7B0A),
    bad = Color(0xFFB3261E),
    isDark = false
)

val LocalAlignaTokens = compositionLocalOf { RehabDarkTokens }

/** Acceso a los tokens del modo×tono actual. */
val alignaTokens: AlignaTokens
    @Composable
    get() = LocalAlignaTokens.current

private val AlignaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/** Space Grotesk (SIL OFL 1.1): 400/500/600/700 instanciados del variable oficial. */
private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

private val AlignaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 72.sp,
        lineHeight = 76.sp, fontFeatureSettings = "tnum", letterSpacing = (-2).sp
    ),
    displayMedium = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 52.sp,
        lineHeight = 56.sp, fontFeatureSettings = "tnum", letterSpacing = (-1).sp
    ),
    displaySmall = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 36.sp,
        lineHeight = 40.sp, fontFeatureSettings = "tnum", letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 32.sp,
        lineHeight = 36.sp, letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 26.sp,
        lineHeight = 30.sp, letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 22.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Normal, fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Normal, fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.Normal, fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        lineHeight = 16.sp, letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 11.sp,
        lineHeight = 16.sp, letterSpacing = 0.5.sp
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
    val tokens = when {
        training && darkTheme -> TrainDarkTokens
        training -> TrainLightTokens
        darkTheme -> RehabDarkTokens
        else -> RehabLightTokens
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Barra de estado fundida con el fondo (nada de verde sólido).
            window.statusBarColor = scheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                scheme.background.luminance() > 0.5f
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAlignaTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, shapes = AlignaShapes, typography = AlignaTypography, content = content)
    }
}
