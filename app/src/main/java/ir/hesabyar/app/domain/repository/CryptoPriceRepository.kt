package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.CoinPrice
import kotlinx.coroutines.flow.StateFlow

/**
 * Optional online price feed for the Finance section. The rest of the app is offline;
 * this repository only runs when the user refreshes or the Finance screen opens.
 */
interface CryptoPriceRepository {
    val prices: StateFlow<Map<String, CoinPrice>>
    val lastUpdated: StateFlow<Long?>
    val isRefreshing: StateFlow<Boolean>

    suspend fun refresh(): PriceRefreshResult
}

sealed interface PriceRefreshResult {
    data class Success(val updated: Int) : PriceRefreshResult
    data class Failed(val message: String) : PriceRefreshResult
}
