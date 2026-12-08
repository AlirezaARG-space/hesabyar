package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.crypto.CryptoCatalog
import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.repository.CryptoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeCryptoRepository(
    initialAssets: List<CryptoAsset> = CryptoCatalog.defaults.mapIndexed { index, asset ->
        asset.copy(id = index + 1L)
    },
    initialWallets: List<CryptoWallet> = emptyList(),
) : CryptoRepository {

    private val assets = MutableStateFlow(initialAssets)
    private val wallets = MutableStateFlow(initialWallets)
    private var nextWalletId = (initialWallets.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAssets(): Flow<List<CryptoAsset>> = assets

    override fun observeWallets(): Flow<List<CryptoWallet>> = wallets

    override suspend fun getAsset(id: Long): CryptoAsset? =
        assets.value.firstOrNull { it.id == id }

    override suspend fun getWallet(id: Long): CryptoWallet? =
        wallets.value.firstOrNull { it.id == id }

    override suspend fun addWallet(wallet: CryptoWallet): Long {
        val id = nextWalletId++
        wallets.update { it + wallet.copy(id = id) }
        return id
    }

    override suspend fun updateWallet(wallet: CryptoWallet) {
        wallets.update { list -> list.map { if (it.id == wallet.id) wallet else it } }
    }

    override suspend fun deleteWallet(wallet: CryptoWallet) {
        wallets.update { list -> list.filterNot { it.id == wallet.id } }
    }

    override suspend fun seedDefaults() {
        if (assets.value.isEmpty()) {
            assets.value = CryptoCatalog.defaults.mapIndexed { index, asset ->
                asset.copy(id = index + 1L)
            }
        }
    }

    fun storedWallets(): List<CryptoWallet> = wallets.value
}
