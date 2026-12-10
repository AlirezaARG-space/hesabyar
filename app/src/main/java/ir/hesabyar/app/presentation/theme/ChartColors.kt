package ir.hesabyar.app.presentation.theme

import androidx.compose.ui.graphics.Color

/**
 * Category colours for the donut chart.
 *
 * Chosen to stay distinct in both light and dark themes; the legend prints the category name
 * next to the swatch so colour is never the only cue.
 */
val chartPalette = listOf(
    Color(0xFF2E7D6F),
    Color(0xFFE08A00),
    Color(0xFF5C6BC0),
    Color(0xFFD81B60),
    Color(0xFF43A047),
    Color(0xFF00838F),
    Color(0xFF8E24AA),
    Color(0xFF6D4C41),
)

fun chartColor(index: Int): Color = chartPalette[index % chartPalette.size]
