package ir.hesabyar.app.data.local

import androidx.room.TypeConverter
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromSpendingBucket(value: SpendingBucket?): String? = value?.name

    @TypeConverter
    fun toSpendingBucket(value: String?): SpendingBucket? = value?.let(SpendingBucket::valueOf)

    @TypeConverter
    fun fromDebtKind(value: DebtKind): String = value.name

    @TypeConverter
    fun toDebtKind(value: String): DebtKind = DebtKind.valueOf(value)
}
