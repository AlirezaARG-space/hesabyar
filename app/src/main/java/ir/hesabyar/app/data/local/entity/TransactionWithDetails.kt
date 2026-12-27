package ir.hesabyar.app.data.local.entity

import androidx.room.Embedded

/** Projection used by transaction list screens (account/category names joined in SQL). */
data class TransactionWithDetails(
    @Embedded val transaction: TransactionEntity,
    val accountName: String?,
    val targetAccountName: String?,
    val accountLastFour: String?,
    val targetAccountLastFour: String?,
    val categoryName: String?,
    val categoryIconName: String?,
    val paymentMethodName: String?,
)
