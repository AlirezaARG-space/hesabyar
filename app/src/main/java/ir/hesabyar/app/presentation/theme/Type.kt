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

val AppTypography = Typography(
    displayLarge = vazir(FontWeight.Bold, 52, 60),
    displayMedium = vazir(FontWeight.Bold, 42, 50),
    displaySmall = vazir(FontWeight.Bold, 34, 42),
    headlineLarge = vazir(FontWeight.SemiBold, 30, 38),
    headlineMedium = vazir(FontWeight.SemiBold, 26, 34),
    headlineSmall = vazir(FontWeight.SemiBold, 23, 30),
    titleLarge = vazir(FontWeight.SemiBold, 20, 28),
    titleMedium = vazir(FontWeight.Medium, 16, 24),
    titleSmall = vazir(FontWeight.Medium, 14, 21),
    bodyLarge = vazir(FontWeight.Normal, 16, 26),
    bodyMedium = vazir(FontWeight.Normal, 14, 24),
    bodySmall = vazir(FontWeight.Normal, 12, 19),
    labelLarge = vazir(FontWeight.Medium, 14, 20),
    labelMedium = vazir(FontWeight.Medium, 12, 16),
    labelSmall = vazir(FontWeight.Medium, 11, 16),
)
