package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "crypto_assets",
    indices = [Index(value = ["symbol"], unique = true)],
)
data class CryptoAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val symbol: String,
    val nameFa: String,
    val nameEn: String,
    val colorHex: String,
    val sortOrder: Int,
    val isPopular: Boolean = true,
)
