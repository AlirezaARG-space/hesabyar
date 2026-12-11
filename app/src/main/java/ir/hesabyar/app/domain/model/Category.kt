package ir.hesabyar.app.domain.model

data class Category(
    val id: Long = 0L,
    val name: String,
    val iconName: String,
    val type: TransactionType,
    val monthlyBudgetRials: Long? = null,
    /** 50/30/20 bucket for expense categories; null means «تعیین‌نشده». */
    val spendingBucket: SpendingBucket? = null,
)
