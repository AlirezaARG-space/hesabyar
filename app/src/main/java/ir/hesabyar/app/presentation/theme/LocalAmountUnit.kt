package ir.hesabyar.app.presentation.theme

import androidx.compose.runtime.compositionLocalOf
import ir.hesabyar.app.util.AmountUnit

/**
 * The user-selected display unit (Toman or Rial). Amounts are always stored in Rials;
 * this local only changes formatting and input interpretation.
 */
val LocalAmountUnit = compositionLocalOf { AmountUnit.TOMAN }
