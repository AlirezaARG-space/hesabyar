package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.CryptoDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.crypto.CryptoCatalog
import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.repository.CryptoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CryptoRepositoryImpl @Inject constructor(
    private val dao: CryptoDao,
) : CryptoRepository {

    override fun observeAssets(): Flow<List<CryptoAsset>> =
        dao.observeAssets().map { rows -> rows.map { it.toDomain() } }

    override fun observeWallets(): Flow<List<CryptoWallet>> =
        dao.observeWallets().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAsset(id: Long): CryptoAsset? = dao.getAsset(id)?.toDomain()

    override suspend fun getWallet(id: Long): CryptoWallet? = dao.getWallet(id)?.toDomain()

    override suspend fun addWallet(wallet: CryptoWallet): Long =
        dao.insertWallet(wallet.copy(id = 0L).toEntity())

    override suspend fun updateWallet(wallet: CryptoWallet) {
        dao.updateWallet(wallet.toEntity())
    }

    override suspend fun deleteWallet(wallet: CryptoWallet) {
        dao.deleteWallet(wallet.toEntity())
    }

    /** Idempotent: the unique symbol index makes repeated app launches harmless. */
    override suspend fun seedDefaults() {
        CryptoCatalog.defaults.forEach { asset ->
            dao.insertAsset(asset.toEntity())
        }
    }
}
