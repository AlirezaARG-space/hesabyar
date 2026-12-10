package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.util.PersianDigits

/**
 * Card label that stays unique when one bank has several cards: «ملی ۴۶۶۳» and «ملی ۳۴۸۹».
 * The short bank name comes from the BIN catalogue, falling back to the stored name.
 */
fun Account.cardLabel(): String =
    cardLabel(bankName, lastFourDigits) ?: bankName

/** Same label when only the joined database columns are available (lists, rows). */
fun cardLabel(bankName: String?, lastFour: String?): String? {
    val short = bankName?.takeIf { it.isNotBlank() }?.let { shortBankName(it) }
    return when {
        short != null && !lastFour.isNullOrBlank() ->
            "$short ${PersianDigits.toPersian(lastFour)}"
        short != null -> short
        !lastFour.isNullOrBlank() -> "کارت ${PersianDigits.toPersian(lastFour)}"
        else -> null
    }
}

/** «بانک ملی ایران» → «ملی», «بانک سامان» → «سامان». */
fun Account.shortBankName(): String = shortBankName(bankName)

fun shortBankName(bankName: String): String =
    IranianBanks.byName(bankName)?.shortNameFa?.takeIf { it.isNotBlank() }
        ?: bankName.removePrefix("بانک ").trim().ifBlank { bankName }
