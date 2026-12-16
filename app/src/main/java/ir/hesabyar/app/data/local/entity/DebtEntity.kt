package ir.hesabyar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.hesabyar.app.domain.model.DebtKind

@Entity(
    tableName = "debts",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("accountId")],
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val creditor: String? = null,
    val kind: DebtKind = DebtKind.BANK,
    val accountId: Long? = null,
    val totalAmountRials: Long,
    val paidAmountRials: Long = 0L,
    val isContinuous: Boolean = false,
    val dueTimestamp: Long? = null,
    val createdAt: Long = 0L,
    @ColumnInfo(defaultValue = "0") val autoLinkSms: Boolean = false,
)
