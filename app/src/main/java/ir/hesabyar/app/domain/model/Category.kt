package ir.hesabyar.app.domain.model

data class Category(
    val id: Long = 0L,
    val name: String,
    val iconName: String,
    val type: TransactionType,
    val monthlyBudgetRials: Long? = null,
    val isArchived: Boolean = false,
)
