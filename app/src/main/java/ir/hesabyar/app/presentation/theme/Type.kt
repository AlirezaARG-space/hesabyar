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

private fun vazir(
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    letterSpacing: Double = 0.0,
) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

fun buildAppTypography(scale: Float = 1f): Typography = Typography(
    displayLarge = vazir(FontWeight.Bold, (52 * scale).toInt(), (60 * scale).toInt()),
    displayMedium = vazir(FontWeight.Bold, (42 * scale).toInt(), (50 * scale).toInt()),
    displaySmall = vazir(FontWeight.Bold, (34 * scale).toInt(), (42 * scale).toInt()),
    headlineLarge = vazir(FontWeight.SemiBold, (30 * scale).toInt(), (38 * scale).toInt()),
    headlineMedium = vazir(FontWeight.SemiBold, (26 * scale).toInt(), (34 * scale).toInt()),
    headlineSmall = vazir(FontWeight.SemiBold, (23 * scale).toInt(), (30 * scale).toInt()),
    titleLarge = vazir(FontWeight.SemiBold, (20 * scale).toInt(), (28 * scale).toInt()),
    titleMedium = vazir(FontWeight.Medium, (16 * scale).toInt(), (24 * scale).toInt()),
    titleSmall = vazir(FontWeight.Medium, (14 * scale).toInt(), (21 * scale).toInt()),
    bodyLarge = vazir(FontWeight.Normal, (16 * scale).toInt(), (26 * scale).toInt()),
    bodyMedium = vazir(FontWeight.Normal, (14 * scale).toInt(), (24 * scale).toInt()),
    bodySmall = vazir(FontWeight.Normal, (12 * scale).toInt(), (19 * scale).toInt()),
    labelLarge = vazir(FontWeight.Medium, (14 * scale).toInt(), (20 * scale).toInt()),
    labelMedium = vazir(FontWeight.Medium, (12 * scale).toInt(), (16 * scale).toInt()),
    labelSmall = vazir(FontWeight.Medium, (11 * scale).toInt(), (16 * scale).toInt()),
)

val AppTypography = buildAppTypography(1f)
