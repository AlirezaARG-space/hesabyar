package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.hesabyar.app.domain.model.TransactionType

/**
 * Queue of parsed bank SMS that could not be assigned to one account.
 *
 * [bodyPreview] is deliberately truncated: the full message is never persisted.
 */
@Entity(
    tableName = "sms_inbox",
    indices = [Index(value = ["hash"], unique = true)],
)
data class SmsInboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountRials: Long,
    val type: TransactionType,
    val timestamp: Long,
    val bankName: String? = null,
    val sender: String,
    val lastFour: String? = null,
    val balanceRials: Long? = null,
    val hash: String,
    val confidence: Float,
    val receivedAt: Long,
    val reason: String,
    val bodyPreview: String,
)
