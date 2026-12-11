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
    /** 50/30/20 bucket; null until the user classifies the category. */
    val spendingBucket: SpendingBucket? = null,
)
