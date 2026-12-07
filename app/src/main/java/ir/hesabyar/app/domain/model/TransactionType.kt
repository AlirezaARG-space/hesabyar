package ir.hesabyar.app.domain.model

/**
 * All monetary values in the domain and database are stored in **Rials** as [Long].
 * The UI converts to Toman for display.
 */
enum class TransactionType {
    INCOME,
    EXPENSE,
    INTERNAL_TRANSFER,
    ;

    val isExpense: Boolean get() = this == EXPENSE
    val isIncome: Boolean get() = this == INCOME
}
