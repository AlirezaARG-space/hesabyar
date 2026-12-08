package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "crypto_wallets",
    foreignKeys = [
        ForeignKey(
            entity = CryptoAssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("assetId")],
)
data class CryptoWalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val assetId: Long,
    val label: String,
    /** Decimal string, e.g. "0.015". Never a Float/Double. */
    val amount: String,
    val valueRials: Long? = null,
    val address: String? = null,
    val isConnected: Boolean = false,
    val updatedAt: Long = 0L,
)
