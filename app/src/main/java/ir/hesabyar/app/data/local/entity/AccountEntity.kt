package ir.hesabyar.app.data.local.entity

import androidx.room.ColumnInfo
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
    /** 16 digits when the account has a card; null for card-less accounts (unique index allows many nulls). */
    val cardNumber: String? = null,
    val accountNumber: String? = null,
    val iban: String? = null,
    val balanceRials: Long = 0L,
    /**
     * Comma-separated sender IDs. The column keeps its historical name so the schema (and
     * therefore an existing database) does not need a migration.
     */
    @ColumnInfo(name = "smsSenderId")
    val smsSenderIdsCsv: String? = null,
    val colorHex: String,
    val isActive: Boolean = true,
    /**
     * Former 0.7.1 single budget, kept only so the accounts table does not need a rebuild.
     * Per-month limits live in `account_budgets`; nothing reads this column any more.
     */
    @Deprecated("Use AccountBudgetRepository; kept for schema compatibility.")
    val monthlyBudgetRials: Long? = null,
    /** Free-form badge such as «حساب پس‌انداز» shown on the budget page. */
    val budgetTag: String? = null,
)
