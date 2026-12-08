package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.repository.CryptoRepository
import ir.hesabyar.app.util.PersianDigits
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

data class CryptoWalletDraft(
    val id: Long = 0L,
    val assetId: Long,
    val label: String,
    val amountText: String,
    val valueRials: Long? = null,
    val address: String? = null,
)

sealed interface SaveCryptoWalletResult {
    data class Saved(val walletId: Long) : SaveCryptoWalletResult
    data object InvalidAmount : SaveCryptoWalletResult
    data object MissingAsset : SaveCryptoWalletResult
}

/**
 * Validates and stores a manually entered crypto wallet.
 *
 * Coin amounts are kept as decimal strings; no Double/Float is ever used for money or
 * coin precision. No price is fetched — [CryptoWalletDraft.valueRials] is user-entered.
 */
@Singleton
class SaveCryptoWalletUseCase @Inject constructor(
    private val cryptoRepository: CryptoRepository,
) {

    suspend operator fun invoke(draft: CryptoWalletDraft): SaveCryptoWalletResult {
        val asset = cryptoRepository.getAsset(draft.assetId)
            ?: return SaveCryptoWalletResult.MissingAsset
        val amount = normalizeAmount(draft.amountText)
            ?: return SaveCryptoWalletResult.InvalidAmount

        val wallet = CryptoWallet(
            id = draft.id,
            assetId = asset.id,
            label = draft.label.trim().ifEmpty { asset.nameFa },
            amount = amount,
            valueRials = draft.valueRials?.takeIf { it > 0L },
            address = draft.address?.trim()?.ifEmpty { null },
            isConnected = false,
            updatedAt = System.currentTimeMillis(),
        )

        return if (draft.id == 0L) {
            SaveCryptoWalletResult.Saved(cryptoRepository.addWallet(wallet))
        } else {
            cryptoRepository.updateWallet(wallet)
            SaveCryptoWalletResult.Saved(draft.id)
        }
    }

    private fun normalizeAmount(raw: String): String? {
        val cleaned = PersianDigits.normalize(raw)
            .replace(",", "")
            .replace("٬", "")
            .replace(" ", "")
            .trim()
        if (!AMOUNT_PATTERN.matches(cleaned)) return null
        val value = cleaned.toBigDecimalOrNull() ?: return null
        if (value <= BigDecimal.ZERO) return null
        if (value.scale() > MAX_DECIMALS) return null
        return value.stripTrailingZeros().toPlainString()
    }

    private companion object {
        const val MAX_DECIMALS = 18
        val AMOUNT_PATTERN = Regex("""\d+(\.\d{1,18})?|\.\d{1,18}""")
    }
}
