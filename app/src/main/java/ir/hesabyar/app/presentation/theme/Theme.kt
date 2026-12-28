package ir.hesabyar.app.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

/** Semantic money colours that stay legible in both themes. */
val incomeColor: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        Color(0xFF16794A)
    } else {
        Color(0xFF7CD9A6)
    }

val expenseColor: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        Color(0xFFB3261E)
    } else {
        Color(0xFFFFB4AB)
    }

val transferColor: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

/** True when the active theme is dark; used to tune soft accent containers. */
@Composable
fun isDarkAppTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** A soft container + readable foreground pair derived from one brand accent. */
data class AccentTone(val container: Color, val content: Color)

/**
 * Turns a saturated accent into a tinted tile background and a matching icon/text colour for the
 * current theme, so the same accent list looks good in light and dark mode.
 */
@Composable
fun accentTone(accent: Color): AccentTone {
    val dark = isDarkAppTheme()
    return AccentTone(
        container = if (dark) accent.mix(Color.Black, 0.45f).copy(alpha = 0.85f) else accent.copy(alpha = 0.14f),
        content = if (dark) accent.mix(Color.White, 0.35f) else accent.mix(Color.Black, 0.14f),
    )
}

val LocalIconStyle = androidx.compose.runtime.staticCompositionLocalOf {
    ir.hesabyar.app.util.AppIconStyle.ROUNDED
}

private fun applyPalette(
    base: androidx.compose.material3.ColorScheme,
    palette: ir.hesabyar.app.util.AppThemePalette,
    darkTheme: Boolean,
): androidx.compose.material3.ColorScheme {
    if (palette == ir.hesabyar.app.util.AppThemePalette.TEAL) return base
    val accent = Color(palette.previewHex)
    return if (darkTheme) {
        val primary = accent.mix(Color.White, 0.42f)
        val container = accent.mix(Color.Black, 0.45f)
        base.copy(
            primary = primary,
            onPrimary = accent.mix(Color.Black, 0.72f),
            primaryContainer = container,
            onPrimaryContainer = accent.mix(Color.White, 0.75f),
            secondary = accent.mix(Color.White, 0.55f).copy(alpha = 0.9f),
            secondaryContainer = accent.mix(Color.Black, 0.58f),
            inversePrimary = accent,
        )
    } else {
        val primary = accent.mix(Color.Black, 0.12f)
        val container = accent.mix(Color.White, 0.80f)
        base.copy(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = container,
            onPrimaryContainer = accent.mix(Color.Black, 0.65f),
            secondary = accent.mix(Color.Black, 0.25f),
            secondaryContainer = accent.mix(Color.White, 0.86f),
            inversePrimary = accent.mix(Color.White, 0.42f),
        )
    }
}

@Composable
fun HesabYarTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    oledTheme: Boolean = false,
    highContrastTheme: Boolean = false,
    palette: ir.hesabyar.app.util.AppThemePalette = ir.hesabyar.app.util.AppThemePalette.TEAL,
    iconStyle: ir.hesabyar.app.util.AppIconStyle = ir.hesabyar.app.util.AppIconStyle.ROUNDED,
    fontScale: ir.hesabyar.app.util.AppFontScale = ir.hesabyar.app.util.AppFontScale.NORMAL,
    fontFamily: ir.hesabyar.app.util.AppFontFamily = ir.hesabyar.app.util.AppFontFamily.VAZIRMATN,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        highContrastTheme -> HighContrastColorScheme
        oledTheme -> applyPalette(OledColorScheme, palette, true)
        darkTheme -> applyPalette(DarkColorScheme, palette, true)
        else -> applyPalette(LightColorScheme, palette, false)
    }
    val typography = buildAppTypography(fontScale.factor, fontFamily)
    androidx.compose.runtime.CompositionLocalProvider(LocalIconStyle provides iconStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
