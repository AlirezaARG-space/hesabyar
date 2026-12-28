package ir.hesabyar.app.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.hesabyar.app.R

/** Single font family for the whole app so no glyph falls back to Roboto. */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

val Estedad = FontFamily(
    Font(R.font.estedad_regular, FontWeight.Normal),
    Font(R.font.estedad_medium, FontWeight.Medium),
    Font(R.font.estedad_semibold, FontWeight.SemiBold),
    Font(R.font.estedad_bold, FontWeight.Bold),
)

private fun textStyleFor(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    letterSpacing: Double = 0.0,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

fun buildAppTypography(
    scale: Float = 1f,
    familyChoice: ir.hesabyar.app.util.AppFontFamily = ir.hesabyar.app.util.AppFontFamily.VAZIRMATN,
): Typography {
    val family = when (familyChoice) {
        ir.hesabyar.app.util.AppFontFamily.VAZIRMATN -> Vazirmatn
        ir.hesabyar.app.util.AppFontFamily.ESTEDAD -> Estedad
        ir.hesabyar.app.util.AppFontFamily.SYSTEM -> FontFamily.SansSerif
        ir.hesabyar.app.util.AppFontFamily.SERIF -> FontFamily.Serif
    }
    return Typography(
        displayLarge = textStyleFor(family, FontWeight.Bold, (52 * scale).toInt(), (60 * scale).toInt()),
        displayMedium = textStyleFor(family, FontWeight.Bold, (42 * scale).toInt(), (50 * scale).toInt()),
        displaySmall = textStyleFor(family, FontWeight.Bold, (34 * scale).toInt(), (42 * scale).toInt()),
        headlineLarge = textStyleFor(family, FontWeight.SemiBold, (30 * scale).toInt(), (38 * scale).toInt()),
        headlineMedium = textStyleFor(family, FontWeight.SemiBold, (26 * scale).toInt(), (34 * scale).toInt()),
        headlineSmall = textStyleFor(family, FontWeight.SemiBold, (23 * scale).toInt(), (30 * scale).toInt()),
        titleLarge = textStyleFor(family, FontWeight.SemiBold, (20 * scale).toInt(), (28 * scale).toInt()),
        titleMedium = textStyleFor(family, FontWeight.Medium, (16 * scale).toInt(), (24 * scale).toInt()),
        titleSmall = textStyleFor(family, FontWeight.Medium, (14 * scale).toInt(), (21 * scale).toInt()),
        bodyLarge = textStyleFor(family, FontWeight.Normal, (16 * scale).toInt(), (26 * scale).toInt()),
        bodyMedium = textStyleFor(family, FontWeight.Normal, (14 * scale).toInt(), (24 * scale).toInt()),
        bodySmall = textStyleFor(family, FontWeight.Normal, (12 * scale).toInt(), (19 * scale).toInt()),
        labelLarge = textStyleFor(family, FontWeight.Medium, (14 * scale).toInt(), (20 * scale).toInt()),
        labelMedium = textStyleFor(family, FontWeight.Medium, (12 * scale).toInt(), (16 * scale).toInt()),
        labelSmall = textStyleFor(family, FontWeight.Medium, (11 * scale).toInt(), (16 * scale).toInt()),
    )
}

val AppTypography = buildAppTypography(1f)
