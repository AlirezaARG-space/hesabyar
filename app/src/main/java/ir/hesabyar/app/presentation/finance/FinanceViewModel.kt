package ir.hesabyar.app.presentation.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.crypto.CryptoValueCalculator
import ir.hesabyar.app.domain.model.CoinPrice
import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.repository.CryptoPriceRepository
import ir.hesabyar.app.domain.repository.CryptoRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.PriceRefreshResult
import ir.hesabyar.app.domain.usecase.CryptoWalletDraft
import ir.hesabyar.app.domain.usecase.SaveCryptoWalletResult
import ir.hesabyar.app.domain.usecase.SaveCryptoWalletUseCase
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.PriceUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

data class AssetHolding(
    val asset: CryptoAsset,
    val wallets: List<CryptoWallet>,
    val totalAmount: String,
    val priceUsd: BigDecimal?,
    val priceToman: BigDecimal?,
    val valueUsd: BigDecimal,
    val valueToman: BigDecimal,
)

data class FinanceUiState(
    val holdings: List<AssetHolding> = emptyList(),
    /** Coins shown in the "popular" row: priced coins plus anything the user actually holds. */
    val popular: List<AssetHolding> = emptyList(),
    val wallets: List<CryptoWallet> = emptyList(),
    val totalValueToman: BigDecimal = BigDecimal.ZERO,
    val totalValueUsd: BigDecimal = BigDecimal.ZERO,
    val prices: Map<String, CoinPrice> = emptyMap(),
    val lastUpdated: Long? = null,
    val isRefreshing: Boolean = false,
    val priceUnit: PriceUnit = PriceUnit.TOMAN,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val isLoading: Boolean = true,
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val cryptoRepository: CryptoRepository,
    private val cryptoPriceRepository: CryptoPriceRepository,
    preferencesRepository: PreferencesRepository,
    private val saveCryptoWallet: SaveCryptoWalletUseCase,
) : ViewModel() {

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    private val priceUnitFlow = MutableStateFlow(PriceUnit.TOMAN)

    private data class PriceState(
        val prices: Map<String, CoinPrice>,
        val lastUpdated: Long?,
        val isRefreshing: Boolean,
    )

    private val priceStateFlow = combine(
        cryptoPriceRepository.prices,
        cryptoPriceRepository.lastUpdated,
        cryptoPriceRepository.isRefreshing,
    ) { prices, lastUpdated, isRefreshing ->
        PriceState(prices, lastUpdated, isRefreshing)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        cryptoRepository.observeAssets(),
        cryptoRepository.observeWallets(),
        preferencesRepository.amountUnit,
        priceStateFlow,
        priceUnitFlow,
    ) { assets, wallets, amountUnit, priceState, priceUnit ->
        val byAsset = wallets.groupBy { it.assetId }
        val usdtToman = priceState.prices["USDT"]?.priceToman
        val holdings = assets.map { asset ->
            val assetWallets = byAsset[asset.id].orEmpty()
            val totalAmount = sumAmounts(assetWallets)
            val price = priceState.prices[asset.symbol]
            val valueToman = if (price != null) {
                CryptoValueCalculator.valueToman(totalAmount, price)
            } else {
                assetWallets.fold(BigDecimal.ZERO) { acc, wallet ->
                    acc + CryptoValueCalculator.manualToman(wallet.valueRials)
                }
            }
            val valueUsd = when {
                price != null -> CryptoValueCalculator.valueUsd(totalAmount, price)
                usdtToman != null && usdtToman > BigDecimal.ZERO ->
                    valueToman.divide(usdtToman, 2, RoundingMode.HALF_UP)
                else -> BigDecimal.ZERO
            }
            AssetHolding(
                asset = asset,
                wallets = assetWallets,
                totalAmount = totalAmount,
                priceUsd = price?.priceUsd,
                priceToman = price?.priceToman,
                valueUsd = valueUsd,
                valueToman = valueToman,
            )
        }
        FinanceUiState(
            holdings = holdings,
            popular = if (priceState.prices.isEmpty()) {
                holdings
            } else {
                holdings.filter { it.priceToman != null || it.wallets.isNotEmpty() }
            },
            wallets = wallets,
            totalValueToman = holdings.fold(BigDecimal.ZERO) { acc, h -> acc + h.valueToman },
            totalValueUsd = holdings.fold(BigDecimal.ZERO) { acc, h -> acc + h.valueUsd },
            prices = priceState.prices,
            lastUpdated = priceState.lastUpdated,
            isRefreshing = priceState.isRefreshing,
            priceUnit = priceUnit,
            amountUnit = amountUnit,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState(),
    )

    fun setPriceUnit(unit: PriceUnit) {
        priceUnitFlow.value = unit
    }

    fun refreshPrices() {
        viewModelScope.launch {
            when (val result = cryptoPriceRepository.refresh()) {
                is PriceRefreshResult.Success ->
                    eventsFlow.emit("قیمت‌ها به‌روز شد (${result.updated} ارز).")
                is PriceRefreshResult.Failed ->
                    eventsFlow.emit(
                        "به‌روزرسانی قیمت ناموفق بود (${result.message})؛ " +
                            "آخرین قیمت‌های ذخیره‌شده نمایش داده می‌شود.",
                    )
            }
        }
    }

    /** Called once when the Finance screen opens; avoids hammering the API. */
    fun refreshIfStale() {
        val last = cryptoPriceRepository.lastUpdated.value
        if (last == null || System.currentTimeMillis() - last > STALE_MS) {
            refreshPrices()
        }
    }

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

    private companion object {
        const val STALE_MS = 15L * 60L * 1000L
    }
}
