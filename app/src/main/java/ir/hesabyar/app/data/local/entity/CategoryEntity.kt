package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.TransactionType

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name", "type"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconName: String,
    val type: TransactionType,
    val monthlyBudgetRials: Long? = null,
    /**
     * Legacy 0.9.0 category mapping. The insight now tracks manual per-month entries in
     * `bucket_entries`, but the column stays so existing schema v6 databases keep validating.
     */
    val spendingBucket: SpendingBucket? = null,
    val isArchived: Boolean = false,
)
