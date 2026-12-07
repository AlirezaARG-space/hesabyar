package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["cardNumber"], unique = true)],
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bankName: String,
    val cardNumber: String,
    val accountNumber: String? = null,
    val iban: String? = null,
    val balanceRials: Long = 0L,
    val smsSenderId: String? = null,
    val colorHex: String,
    val isActive: Boolean = true,
)
