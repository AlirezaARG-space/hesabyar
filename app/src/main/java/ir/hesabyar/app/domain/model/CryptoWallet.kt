package ir.hesabyar.app.domain.model

/**
 * A manually maintained crypto wallet.
 *
 * [amount] is a decimal string (e.g. "0.015") so coin precision is never lost to
 * floating point. [valueRials] is an optional manual fiat valuation in Rials.
 * [isConnected] stays false until an offline wallet-connection flow exists.
 */
data class CryptoWallet(
    val id: Long = 0L,
    val assetId: Long,
    val label: String,
    val amount: String,
    val valueRials: Long? = null,
    val address: String? = null,
    val isConnected: Boolean = false,
    val updatedAt: Long = 0L,
)
