package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.bank.IranianBanks

/**
 * One original, licence-safe emblem per supported Iranian bank, plus a generic bank building for
 * accounts whose bank name is not in the catalogue. Symbols are drawn in [BankLogo] from simple
 * geometry; official bank logos are trademarked and are intentionally not bundled.
 */
enum class BankSymbol {
    MELLI,
    MELLAT,
    SAMAN,
    PASARGAD,
    KESHAVARZI,
    SEPAH,
    TEJARAT,
    SADERAT,
    EN_BANK,
    PARSIAN,
    BLUBANK,
    SHAHR,
    AYANDEH,
    REFAH,
    MIDDLE_EAST,
    GENERIC,
}

object BankSymbols {

    /** Symbol for a stored Persian bank name; matches the catalogue first, then keywords. */
    fun symbolFor(bankName: String?): BankSymbol {
        val name = bankName?.trim().orEmpty()
        if (name.isEmpty()) return BankSymbol.GENERIC
        IranianBanks.byName(name)?.let { bank ->
            return when (bank.nameEn) {
                "Bank Melli" -> BankSymbol.MELLI
                "Bank Mellat" -> BankSymbol.MELLAT
                "Bank Saman" -> BankSymbol.SAMAN
                "Bank Pasargad" -> BankSymbol.PASARGAD
                "Bank Keshavarzi" -> BankSymbol.KESHAVARZI
                "Bank Sepah" -> BankSymbol.SEPAH
                "Bank Tejarat" -> BankSymbol.TEJARAT
                "Bank Saderat" -> BankSymbol.SADERAT
                "EN Bank" -> BankSymbol.EN_BANK
                "Bank Parsian" -> BankSymbol.PARSIAN
                "BluBank" -> BankSymbol.BLUBANK
                "Bank Shahr" -> BankSymbol.SHAHR
                "Bank Ayandeh" -> BankSymbol.AYANDEH
                "Bank Refah" -> BankSymbol.REFAH
                "Middle East Bank" -> BankSymbol.MIDDLE_EAST
                else -> BankSymbol.GENERIC
            }
        }
        val lower = name.lowercase()
        return when {
            "ملی" in name || "melli" in lower -> BankSymbol.MELLI
            "ملت" in name || "mellat" in lower -> BankSymbol.MELLAT
            "سامان" in name || "saman" in lower -> BankSymbol.SAMAN
            "پاسارگاد" in name || "pasargad" in lower -> BankSymbol.PASARGAD
            "کشاورزی" in name || "keshavarz" in lower -> BankSymbol.KESHAVARZI
            "سپه" in name || "sepah" in lower -> BankSymbol.SEPAH
            "تجارت" in name || "tejarat" in lower -> BankSymbol.TEJARAT
            "صادرات" in name || "saderat" in lower -> BankSymbol.SADERAT
            "اقتصاد" in name || "en bank" in lower || "enbank" in lower -> BankSymbol.EN_BANK
            "پارسیان" in name || "parsian" in lower -> BankSymbol.PARSIAN
            "بلو" in name || "blu" in lower -> BankSymbol.BLUBANK
            "شهر" in name || "shahr" in lower -> BankSymbol.SHAHR
            "آینده" in name || "ayandeh" in lower -> BankSymbol.AYANDEH
            "رفاه" in name || "refah" in lower -> BankSymbol.REFAH
            "خاورمیانه" in name || "khavar" in lower || "middle east" in lower -> BankSymbol.MIDDLE_EAST
            else -> BankSymbol.GENERIC
        }
    }
}
