package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlin.math.roundToInt

/** One expense category and how much of its monthly budget is used. */
data class CategoryBudgetStatus(
    val categoryId: Long,
    val name: String,
    val iconName: String?,
    val budgetRials: Long,
    val spentRials: Long,
) {
    val remainingRials: Long get() = budgetRials - spentRials
    val isOverBudget: Boolean get() = spentRials > budgetRials

    /** 0..∞; over-budget rows report more than 100, never clamped. */
    val usedPercent: Int
        get() = if (budgetRials <= 0L) {
            0
        } else {
            ((spentRials.toDouble() / budgetRials.toDouble()) * 100.0).roundToInt()
        }
}

/** Budget state of every expense category that has a limit, plus the combined totals. */
data class BudgetSummary(
    val rows: List<CategoryBudgetStatus> = emptyList(),
    val totalBudgetRials: Long = 0L,
    val totalSpentRials: Long = 0L,
) {
    val hasBudgets: Boolean get() = rows.isNotEmpty()
    val remainingRials: Long get() = totalBudgetRials - totalSpentRials
    val isOverBudget: Boolean get() = hasBudgets && totalSpentRials > totalBudgetRials
    val usedPercent: Int
        get() = if (totalBudgetRials <= 0L) {
            0
        } else {
            ((totalSpentRials.toDouble() / totalBudgetRials.toDouble()) * 100.0).roundToInt()
        }
}

/**
 * Pure monthly budget math. A category limit is compared with the expense transactions that
 * carry that category inside the Jalali month. Internal transfers are not expenses, so they
 * never consume a budget, and uncategorized spending is left out of the per-category totals
 * rather than being hidden inside another category.
 */
object BudgetCalculator {

    /** Expense totals per category id for [month]; categories with no spending are absent. */
    fun spentByCategory(
        transactions: List<Transaction>,
        month: JalaliDate,
    ): Map<Long, Long> {
        val range = JalaliCalendar.monthRange(month)
        return transactions.asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in range }
            .mapNotNull { transaction -> transaction.categoryId?.let { it to transaction.amountRials } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) -> amounts.sum() }
    }

    /**
     * Budgets for [month]. Categories without a positive limit are ignored, so the list can be
     * the whole expense tree. Rows are ordered by usage (over-budget first), then by name.
     */
    fun summarize(
        categories: List<Category>,
        transactions: List<Transaction>,
        month: JalaliDate,
    ): BudgetSummary {
        val spent = spentByCategory(transactions, month)
        val rows = categories.asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .mapNotNull { category ->
                val budget = category.monthlyBudgetRials?.takeIf { it > 0L } ?: return@mapNotNull null
                CategoryBudgetStatus(
                    categoryId = category.id,
                    name = category.name,
                    iconName = category.iconName,
                    budgetRials = budget,
                    spentRials = spent[category.id] ?: 0L,
                )
            }
            .sortedWith(compareByDescending<CategoryBudgetStatus> { it.usedPercent }.thenBy { it.name })
            .toList()

        return BudgetSummary(
            rows = rows,
            totalBudgetRials = rows.sumOf { it.budgetRials },
            totalSpentRials = rows.sumOf { it.spentRials },
        )
    }
}
