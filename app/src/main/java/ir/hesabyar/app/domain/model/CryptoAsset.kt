package ir.hesabyar.app.domain.model

/**
 * A digital coin supported by the offline Finance section.
 *
 * Prices are never fetched from the network. A wallet's fiat value is whatever the user
 * enters manually, in Rials.
 */
data class CryptoAsset(
    val id: Long = 0L,
    val symbol: String,
    val nameFa: String,
    val nameEn: String,
    val colorHex: String,
    val sortOrder: Int,
    val isPopular: Boolean = true,
)
