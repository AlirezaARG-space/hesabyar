package ir.hesabyar.app.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.UiMoney

/** When true, every displayed amount is replaced by [PRIVACY_MASK]. Forms stay usable. */
val LocalPrivacyMode = compositionLocalOf { false }

const val PRIVACY_MASK = "••••••"

/** Amount for read-only screens; masked while privacy mode is on. */
@Composable
fun privateMoney(
    rials: Long,
    unit: AmountUnit,
    withUnit: Boolean = true,
): String = if (LocalPrivacyMode.current) PRIVACY_MASK else UiMoney.display(rials, unit, withUnit)

/** Digits only (no unit label) for compact rows; masked while privacy mode is on. */
@Composable
fun privateDigits(rials: Long, unit: AmountUnit): String =
    if (LocalPrivacyMode.current) PRIVACY_MASK else UiMoney.digits(rials, unit)
