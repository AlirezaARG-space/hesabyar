package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.hesabyar.app.domain.model.TransactionType

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetAccountId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PaymentMethodEntity::class,
            parentColumns = ["id"],
            childColumns = ["paymentMethodId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("accountId"),
        Index("targetAccountId"),
        Index("categoryId"),
        Index("paymentMethodId"),
        Index("timestamp"),
        Index(value = ["rawSmsHash"], unique = true),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val targetAccountId: Long? = null,
    val type: TransactionType,
    val amountRials: Long,
    val categoryId: Long? = null,
    val timestamp: Long,
    val description: String? = null,
    /** SHA-256 of sender + normalised body + time window; null for manual rows. */
    val rawSmsHash: String? = null,
    val isManual: Boolean = true,
    /** Bank-reported balance after this row, when the source message carried one. */
    val balanceAfterRials: Long? = null,
    /** Linked debt repayment, when this expense counts toward a debt (see `Transaction`). */
    val debtId: Long? = null,
    val debtAppliedRials: Long? = null,
    /** Optional payment/receipt method (v12). Cleared when that method is deleted. */
    val paymentMethodId: Long? = null,
    /** Optional receipt photo content URI in `Pictures/HesabYar/` (v13). */
    val attachmentUri: String? = null,
)
