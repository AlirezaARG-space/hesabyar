package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val targetAmountRials: Long,
    val currentAmountRials: Long = 0L,
    val deadlineTimestamp: Long? = null,
)
