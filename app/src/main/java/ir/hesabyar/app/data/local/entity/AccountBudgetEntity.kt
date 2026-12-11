package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One account's budget for one Jalali month.
 *
 * The unique index keeps a single limit per account per month; changing a limit replaces
 * the row. Deleting the account removes its budgets in the same transaction.
 */
@Entity(
    tableName = "account_budgets",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["accountId", "year", "month"], unique = true),
    ],
)
data class AccountBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val year: Int,
    val month: Int,
    val budgetRials: Long,
)
