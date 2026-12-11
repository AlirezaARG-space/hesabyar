package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetCalculatorTest {

    private val month = JalaliDate(1405, 9, 1)
    private val previousMonth = JalaliDate(1405, 8, 1)

    private fun category(
        id: Long,
        name: String,
        budgetRials: Long? = null,
        type: TransactionType = TransactionType.EXPENSE,
    ) = Category(
        id = id,
        name = name,
        iconName = "restaurant",
        type = type,
        monthlyBudgetRials = budgetRials,
    )

    private fun tx(
        amount: Long,
        categoryId: Long?,
        date: JalaliDate = month,
        type: TransactionType = TransactionType.EXPENSE,
    ) = Transaction(
        accountId = 1L,
        type = type,
        amountRials = amount,
        categoryId = categoryId,
        timestamp = JalaliCalendar.toEpochMillis(date),
    )

    @Test
    fun `summarize reports spend, remaining and combined totals`() {
        val categories = listOf(
            category(1L, "خوراک", budgetRials = 5_000_000L),
            category(2L, "حمل‌ونقل", budgetRials = 2_000_000L),
            category(3L, "خرید"),
        )
        val transactions = listOf(
            tx(3_000_000L, 1L),
            tx(1_500_000L, 1L),
            tx(500_000L, 2L),
            tx(9_000_000L, 3L),
        )

        val summary = BudgetCalculator.summarize(categories, transactions, month)

        assertEquals(2, summary.rows.size)
        assertTrue(summary.hasBudgets)
        assertEquals(7_000_000L, summary.totalBudgetRials)
        assertEquals(5_000_000L, summary.totalSpentRials)
        assertEquals(2_000_000L, summary.remainingRials)
        assertFalse(summary.isOverBudget)
        assertEquals(71, summary.usedPercent)

        val food = summary.rows.first { it.name == "خوراک" }
        assertEquals(4_500_000L, food.spentRials)
        assertEquals(500_000L, food.remainingRials)
        assertEquals(90, food.usedPercent)
        assertFalse(food.isOverBudget)
    }

    @Test
    fun `over-budget categories are flagged and ordered first`() {
        val categories = listOf(
            category(1L, "خوراک", budgetRials = 1_000_000L),
            category(2L, "سفر", budgetRials = 1_500_000L),
        )
        val transactions = listOf(
            tx(2_000_000L, 1L),
            tx(1_000_000L, 2L),
        )

        val summary = BudgetCalculator.summarize(categories, transactions, month)

        val food = summary.rows.first()
        assertEquals("خوراک", food.name)
        assertTrue(food.isOverBudget)
        assertEquals(200, food.usedPercent)
        assertEquals(-1_000_000L, food.remainingRials)
        assertTrue(summary.isOverBudget)
    }

    @Test
    fun `income, transfers, other months and uncategorized rows are not spent`() {
        val categories = listOf(category(1L, "خوراک", budgetRials = 5_000_000L))
        val transactions = listOf(
            tx(1_000_000L, 1L),
            tx(4_000_000L, 1L, type = TransactionType.INCOME),
            tx(4_000_000L, 1L, type = TransactionType.INTERNAL_TRANSFER),
            tx(2_000_000L, 1L, date = previousMonth),
            tx(3_000_000L, null),
        )

        val summary = BudgetCalculator.summarize(categories, transactions, month)

        assertEquals(1_000_000L, summary.totalSpentRials)
        assertEquals(20, summary.rows.single().usedPercent)
    }

    @Test
    fun `a zero or missing budget is treated as not set`() {
        val categories = listOf(
            category(1L, "خوراک", budgetRials = 0L),
            category(2L, "قبوض"),
        )

        val summary = BudgetCalculator.summarize(
            categories,
            listOf(tx(1_000_000L, 1L), tx(2_000_000L, 2L)),
            month,
        )

        assertFalse(summary.hasBudgets)
        assertEquals(0L, summary.totalBudgetRials)
        assertEquals(0L, summary.totalSpentRials)
        assertEquals(0, summary.usedPercent)
    }

    @Test
    fun `spentByCategory groups only the requested Jalali month`() {
        val spent = BudgetCalculator.spentByCategory(
            listOf(
                tx(1_000_000L, 1L),
                tx(2_500_000L, 1L),
                tx(500_000L, 2L),
                tx(7_000_000L, 1L, date = previousMonth),
            ),
            month,
        )

        assertEquals(3_500_000L, spent[1L])
        assertEquals(500_000L, spent[2L])
        assertEquals(2, spent.size)
    }
}
