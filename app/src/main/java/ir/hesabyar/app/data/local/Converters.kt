package ir.hesabyar.app.data.local

import androidx.room.TypeConverter
import ir.hesabyar.app.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}
