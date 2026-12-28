package ir.hesabyar.app.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Brand palette. The app keeps a deep teal identity with warm gold and fresh green/blue accents;
 * every accent works on both light and dark surfaces through [accentTone].
 */
object AppAccents {
    val Teal = Color(0xFF00897B)
    val Emerald = Color(0xFF2E7D32)
    val Mint = Color(0xFF12B886)
    val Amber = Color(0xFFE08A00)
    val Orange = Color(0xFFEF6C00)
    val Coral = Color(0xFFD84315)
    val Rose = Color(0xFFD81B60)
    val Violet = Color(0xFF7E57C2)
    val Indigo = Color(0xFF3F51B5)
    val Blue = Color(0xFF1E88E5)
    val Sky = Color(0xFF0288D1)
    val Cyan = Color(0xFF0097A7)
    val Slate = Color(0xFF546E7A)
    val Gold = Color(0xFFC99A3F)
}

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB2E9DD),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A635E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2E9E3),
    onSecondaryContainer = Color(0xFF06201C),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE0A6),
    onTertiaryContainer = Color(0xFF2B1A00),
    background = Color(0xFFF1F5F3),
    onBackground = Color(0xFF131B19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF131B19),
    surfaceVariant = Color(0xFFDFE9E6),
    onSurfaceVariant = Color(0xFF3E4A47),
    outline = Color(0xFF6B7975),
    outlineVariant = Color(0xFFC3CFCB),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = Color(0xFF2B3331),
    inverseOnSurface = Color(0xFFEDF2F0),
    inversePrimary = Color(0xFF7FD8CB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FBFA),
    surfaceContainer = Color(0xFFEEF4F2),
    surfaceContainerHigh = Color(0xFFE7EFEC),
    surfaceContainerHighest = Color(0xFFE0E9E6),
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7FD8CB),
    onPrimary = Color(0xFF003730),
    primaryContainer = Color(0xFF005046),
    onPrimaryContainer = Color(0xFFA9EFE3),
    secondary = Color(0xFFB1CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF2F4A45),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFF0C568),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5C4300),
    onTertiaryContainer = Color(0xFFFFE0A6),
    background = Color(0xFF090F0E),
    onBackground = Color(0xFFDDE6E3),
    surface = Color(0xFF101918),
    onSurface = Color(0xFFDDE6E3),
    surfaceVariant = Color(0xFF25322F),
    onSurfaceVariant = Color(0xFFB8C7C3),
    outline = Color(0xFF839390),
    outlineVariant = Color(0xFF364744),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFDDE6E3),
    inverseOnSurface = Color(0xFF2B3331),
    inversePrimary = Color(0xFF00695C),
    surfaceContainerLowest = Color(0xFF0B1211),
    surfaceContainerLow = Color(0xFF131D1B),
    surfaceContainer = Color(0xFF172321),
    surfaceContainerHigh = Color(0xFF1E2B29),
    surfaceContainerHighest = Color(0xFF263431),
)

/** Pure-black surface scheme for OLED displays (saves power and prevents burn-in). */
val OledColorScheme = DarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF050505),
    surfaceContainerHighest = Color(0xFF0A0A0A),
    surfaceVariant = Color(0xFF050505),
    outline = Color(0xFF9FB0AC),
    outlineVariant = Color(0xFF3E4D4A),
)

/** High-contrast accessibility scheme: pure black background, crisp white text and bright yellow accents. */
val HighContrastColorScheme = DarkColorScheme.copy(
    primary = Color(0xFFFFEA00),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF2B2600),
    onPrimaryContainer = Color(0xFFFFF59D),
    secondary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1F1F1F),
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceTint = Color.Transparent,
    surfaceVariant = Color(0xFF0A0A0A),
    onSurfaceVariant = Color(0xFFEAEAEA),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF0A0A0A),
    surfaceContainerHighest = Color(0xFF141414),
    outline = Color(0xFFFFFFFF),
    outlineVariant = Color(0xFFBDBDBD),
    error = Color(0xFFFF5252),
    onError = Color(0xFF000000),
)

/** Linear blend between two colours; [ratio] 0 keeps this colour, 1 returns [other]. */
fun Color.mix(other: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = alpha + (other.alpha - alpha) * t,
    )
}
