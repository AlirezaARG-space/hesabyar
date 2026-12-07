package ir.hesabyar.app.domain.model

/**
 * Metadata for an Iranian bank. [bins] are the card-number prefixes used for
 * auto-detection; longer prefixes must win (e.g. BluBank 62198619 vs Saman 621986).
 */
data class BankInfo(
    val nameFa: String,
    val shortNameFa: String,
    val nameEn: String,
    val colorHex: String,
    val bins: List<String>,
)
