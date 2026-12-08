package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import kotlinx.coroutines.flow.Flow

interface CryptoRepository {
    fun observeAssets(): Flow<List<CryptoAsset>>
    fun observeWallets(): Flow<List<CryptoWallet>>
    suspend fun getAsset(id: Long): CryptoAsset?
    suspend fun getWallet(id: Long): CryptoWallet?
    suspend fun addWallet(wallet: CryptoWallet): Long
    suspend fun updateWallet(wallet: CryptoWallet)
    suspend fun deleteWallet(wallet: CryptoWallet)
    suspend fun seedDefaults()
}
