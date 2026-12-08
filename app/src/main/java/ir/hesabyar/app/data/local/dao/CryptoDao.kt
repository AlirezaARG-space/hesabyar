package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.hesabyar.app.data.local.entity.CryptoAssetEntity
import ir.hesabyar.app.data.local.entity.CryptoWalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CryptoDao {

    @Query("SELECT * FROM crypto_assets ORDER BY sortOrder ASC, id ASC")
    fun observeAssets(): Flow<List<CryptoAssetEntity>>

    @Query("SELECT * FROM crypto_wallets ORDER BY updatedAt DESC")
    fun observeWallets(): Flow<List<CryptoWalletEntity>>

    @Query("SELECT * FROM crypto_wallets WHERE assetId = :assetId ORDER BY updatedAt DESC")
    fun observeWalletsForAsset(assetId: Long): Flow<List<CryptoWalletEntity>>

    @Query("SELECT * FROM crypto_assets WHERE id = :id")
    suspend fun getAsset(id: Long): CryptoAssetEntity?

    @Query("SELECT * FROM crypto_assets WHERE symbol = :symbol")
    suspend fun getAssetBySymbol(symbol: String): CryptoAssetEntity?

    @Query("SELECT * FROM crypto_wallets WHERE id = :id")
    suspend fun getWallet(id: Long): CryptoWalletEntity?

    @Query("SELECT COUNT(*) FROM crypto_assets")
    suspend fun countAssets(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAsset(entity: CryptoAssetEntity): Long

    @Insert
    suspend fun insertWallet(entity: CryptoWalletEntity): Long

    @Update
    suspend fun updateWallet(entity: CryptoWalletEntity)

    @Delete
    suspend fun deleteWallet(entity: CryptoWalletEntity)
}
