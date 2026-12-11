package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountBudgetCalculatorTest {

    private val month = JalaliDate(1405, 9, 1)
    private val nextMonth = JalaliDate(1405, 10, 1)
    private val previousMonth = JalaliDate(1405, 8, 1)

    private fun account(
        id: Long,
        lastFour: String,
        tag: String? = null,
        active: Boolean = true,
    ) = Account(
        id = id,
        bankName = "بانک ملی ایران",
        cardNumber = "603799000000$lastFour",
        balanceRials = 10_000_000L,
        colorHex = "#123456",
        isActive = active,
        budgetTag = tag,
    )

    private fun budget(
        accountId: Long,
        amount: Long,
        date: JalaliDate = month,
    ) = AccountBudget(
        accountId = accountId,
        year = date.year,
        month = date.month,
        budgetRials = amount,
    )

    private fun tx(
        amount: Long,
        accountId: Long = 1L,
        categoryId: Long? = null,
        date: JalaliDate = month,
        type: TransactionType = TransactionType.EXPENSE,
        manual: Boolean = false,
    ) = Transaction(
        accountId = accountId,
        type = type,
        amountRials = amount,
        categoryId = categoryId,
        timestamp = JalaliCalendar.toEpochMillis(date),
        isManual = manual,
    )

    @Test
    fun `summarize reports spend, remaining and combined totals`() {
        val accounts = listOf(
            account(1L, "4663", tag = "حساب پس‌انداز"),
            account(2L, "3489"),
            account(3L, "5127"),
        )
        val budgets = listOf(
            budget(1L, 5_000_000L),
            budget(2L, 2_000_000L),
        )
        val transactions = listOf(
            tx(3_000_000L, accountId = 1L),
            tx(1_500_000L, accountId = 1L),
            tx(500_000L, accountId = 2L),
            tx(9_000_000L, accountId = 3L),
        )

        val summary = AccountBudgetCalculator.summarize(accounts, budgets, transactions, month)

        assertEquals(2, summary.rows.size)
        assertTrue(summary.hasBudgets)
        assertEquals(7_000_000L, summary.totalBudgetRials)
        assertEquals(5_000_000L, summary.totalSpentRials)
        assertEquals(2_000_000L, summary.remainingRials)
        assertFalse(summary.isOverBudget)
        assertEquals(71, summary.usedPercent)

        val savings = summary.rows.first { it.accountId == 1L }
        assertEquals(4_500_000L, savings.spentRials)
        assertEquals(500_000L, savings.remainingRials)
        assertEquals(90, savings.usedPercent)
        assertEquals("حساب پس‌انداز", savings.tag)
        assertFalse(savings.isOverBudget)
    }

    @Test
    fun `uncategorized SMS expenses still count against the account`() {
        val accounts = listOf(account(1L, "4663"))
        val transactions = listOf(
            tx(1_250_000L, accountId = 1L, categoryId = null),
        )

        val summary = AccountBudgetCalculator.summarize(
            accounts,
            listOf(budget(1L, 1_000_000L)),
            transactions,
            month,
        )

        val row = summary.rows.single()
        assertEquals(1_250_000L, row.spentRials)
        assertTrue(row.isOverBudget)
        assertEquals(125, row.usedPercent)
    }

    @Test
    fun `over-budget accounts are flagged and ordered first`() {
        val accounts = listOf(
            account(1L, "4663"),
            account(2L, "3489"),
        )
        val transactions = listOf(
            tx(2_000_000L, accountId = 1L),
            tx(1_000_000L, accountId = 2L),
        )

        val summary = AccountBudgetCalculator.summarize(
            accounts,
            listOf(budget(1L, 1_000_000L), budget(2L, 1_500_000L)),
            transactions,
            month,
        )

        val first = summary.rows.first()
        assertEquals(1L, first.accountId)
        assertTrue(first.isOverBudget)
        assertEquals(200, first.usedPercent)
        assertEquals(-1_000_000L, first.remainingRials)
        assertTrue(summary.isOverBudget)
    }

    @Test
    fun `income, transfers, other months and inactive accounts are not budgeted`() {
        val accounts = listOf(
            account(1L, "4663"),
            account(2L, "3489", active = false),
        )
        val transactions = listOf(
            tx(1_000_000L, accountId = 1L),
            tx(4_000_000L, accountId = 1L, type = TransactionType.INCOME),
            tx(4_000_000L, accountId = 1L, type = TransactionType.INTERNAL_TRANSFER),
            tx(2_000_000L, accountId = 1L, date = previousMonth),
            tx(3_000_000L, accountId = 3L),
        )

        val summary = AccountBudgetCalculator.summarize(
            accounts,
            listOf(budget(1L, 5_000_000L), budget(2L, 5_000_000L)),
            transactions,
            month,
        )

        assertEquals(1, summary.rows.size)
        assertEquals(1_000_000L, summary.totalSpentRials)
        assertEquals(20, summary.rows.single().usedPercent)
    }

    @Test
    fun `a zero or missing budget is treated as not set`() {
        val accounts = listOf(
            account(1L, "4663"),
            account(2L, "3489"),
        )

        val summary = AccountBudgetCalculator.summarize(
            accounts,
            listOf(budget(1L, 0L)),
            listOf(tx(1_000_000L, accountId = 1L), tx(2_000_000L, accountId = 2L)),
            month,
        )

        assertFalse(summary.hasBudgets)
        assertEquals(0L, summary.totalBudgetRials)
        assertEquals(0L, summary.totalSpentRials)
        assertEquals(0, summary.usedPercent)
    }

    @Test
    fun `next month uses its own budget and has no spending yet`() {
        val accounts = listOf(account(1L, "4663"))
        val budgets = listOf(
            budget(1L, 5_000_000L, month),
            budget(1L, 9_000_000L, nextMonth),
        )
        val transactions = listOf(tx(4_000_000L, accountId = 1L, date = month))

        val current = AccountBudgetCalculator.summarize(accounts, budgets, transactions, month)
        assertEquals(5_000_000L, current.totalBudgetRials)
        assertEquals(4_000_000L, current.totalSpentRials)

        val planned = AccountBudgetCalculator.summarize(accounts, budgets, transactions, nextMonth)
        assertEquals(9_000_000L, planned.totalBudgetRials)
        assertEquals(0L, planned.totalSpentRials)
        assertEquals(0, planned.usedPercent)
        assertEquals(9_000_000L, planned.rows.single().budgetRials)
    }

    @Test
    fun `spentByAccount groups only the requested Jalali month`() {
        val spent = AccountBudgetCalculator.spentByAccount(
            listOf(
                tx(1_000_000L, accountId = 1L),
                tx(2_500_000L, accountId = 1L),
                tx(500_000L, accountId = 2L),
                tx(7_000_000L, accountId = 1L, date = previousMonth),
                tx(9_000_000L, accountId = 1L, type = TransactionType.INCOME),
            ),
            month,
        )

        assertEquals(3_500_000L, spent[1L])
        assertEquals(500_000L, spent[2L])
        assertEquals(2, spent.size)
    }
}
