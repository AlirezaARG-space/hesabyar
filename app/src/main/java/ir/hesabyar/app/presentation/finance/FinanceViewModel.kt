package ir.hesabyar.app.presentation.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.repository.CryptoRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.usecase.CryptoWalletDraft
import ir.hesabyar.app.domain.usecase.SaveCryptoWalletResult
import ir.hesabyar.app.domain.usecase.SaveCryptoWalletUseCase
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class AssetHolding(
    val asset: CryptoAsset,
    val wallets: List<CryptoWallet>,
    val totalAmount: String,
    val totalValueRials: Long,
)

data class FinanceUiState(
    val holdings: List<AssetHolding> = emptyList(),
    val wallets: List<CryptoWallet> = emptyList(),
    val totalValueRials: Long = 0L,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val isLoading: Boolean = true,
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val cryptoRepository: CryptoRepository,
    preferencesRepository: PreferencesRepository,
    private val saveCryptoWallet: SaveCryptoWalletUseCase,
) : ViewModel() {

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<FinanceUiState> = combine(
        cryptoRepository.observeAssets(),
        cryptoRepository.observeWallets(),
        preferencesRepository.amountUnit,
    ) { assets, wallets, unit ->
        val byAsset = wallets.groupBy { it.assetId }
        val holdings = assets.map { asset ->
            val assetWallets = byAsset[asset.id].orEmpty()
            AssetHolding(
                asset = asset,
                wallets = assetWallets,
                totalAmount = sumAmounts(assetWallets),
                totalValueRials = assetWallets.sumOf { it.valueRials ?: 0L },
            )
        }
        FinanceUiState(
            holdings = holdings,
            wallets = wallets,
            totalValueRials = wallets.sumOf { it.valueRials ?: 0L },
            amountUnit = unit,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState(),
    )

    fun saveWallet(draft: CryptoWalletDraft) {
        viewModelScope.launch {
            when (saveCryptoWallet(draft)) {
                is SaveCryptoWalletResult.Saved ->
                    eventsFlow.emit("کیف پول با موفقیت ذخیره شد.")
                SaveCryptoWalletResult.InvalidAmount ->
                    eventsFlow.emit("مقدار ارز معتبر نیست؛ از عدد مثبت و حداکثر ۱۸ رقم اعشار استفاده کنید.")
                SaveCryptoWalletResult.MissingAsset ->
                    eventsFlow.emit("ارز انتخاب‌شده پیدا نشد.")
            }
        }
    }

    fun deleteWallet(wallet: CryptoWallet) {
        viewModelScope.launch {
            cryptoRepository.deleteWallet(wallet)
            eventsFlow.emit("کیف پول حذف شد.")
        }
    }

    fun connectWallet() {
        eventsFlow.tryEmit(
            "اتصال کیف پول در نسخه‌های بعدی فعال می‌شود؛ فعلاً موجودی را دستی وارد کنید.",
        )
    }

    private fun sumAmounts(wallets: List<CryptoWallet>): String {
        if (wallets.isEmpty()) return "0"
        val total = wallets.fold(BigDecimal.ZERO) { acc, wallet ->
            acc + (wallet.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO)
        }
        return total.stripTrailingZeros().toPlainString()
    }
}
