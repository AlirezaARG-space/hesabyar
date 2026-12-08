package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A bank-reported balance awaiting explicit user confirmation.
 */
@Entity(
    tableName = "reconciliations",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("accountId"),
        Index("transactionId"),
    ],
)
data class ReconciliationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val transactionId: Long? = null,
    val parsedBalanceRials: Long,
    val currentBalanceRials: Long,
    val observedAt: Long,
    val resolvedAt: Long? = null,
    /** "APPLIED" or "DISMISSED"; null while pending. */
    val resolution: String? = null,
)
