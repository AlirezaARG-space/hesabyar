package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Account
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
    private val previousMonth = JalaliDate(1405, 8, 1)

    private fun account(
        id: Long,
        lastFour: String,
        budgetRials: Long? = null,
        tag: String? = null,
        active: Boolean = true,
    ) = Account(
        id = id,
        bankName = "بانک ملی ایران",
        cardNumber = "603799000000$lastFour",
        balanceRials = 10_000_000L,
        colorHex = "#123456",
        isActive = active,
        monthlyBudgetRials = budgetRials,
        budgetTag = tag,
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
            account(1L, "4663", budgetRials = 5_000_000L, tag = "حساب پس‌انداز"),
            account(2L, "3489", budgetRials = 2_000_000L),
            account(3L, "5127"),
        )
        val transactions = listOf(
            tx(3_000_000L, accountId = 1L),
            tx(1_500_000L, accountId = 1L),
            tx(500_000L, accountId = 2L),
            tx(9_000_000L, accountId = 3L),
        )

        val summary = AccountBudgetCalculator.summarize(accounts, transactions, month)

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
        val accounts = listOf(account(1L, "4663", budgetRials = 1_000_000L))
        val transactions = listOf(
            tx(1_250_000L, accountId = 1L, categoryId = null),
        )

        val summary = AccountBudgetCalculator.summarize(accounts, transactions, month)

        val row = summary.rows.single()
        assertEquals(1_250_000L, row.spentRials)
        assertTrue(row.isOverBudget)
        assertEquals(125, row.usedPercent)
    }

    @Test
    fun `over-budget accounts are flagged and ordered first`() {
        val accounts = listOf(
            account(1L, "4663", budgetRials = 1_000_000L),
            account(2L, "3489", budgetRials = 1_500_000L),
        )
        val transactions = listOf(
            tx(2_000_000L, accountId = 1L),
            tx(1_000_000L, accountId = 2L),
        )

        val summary = AccountBudgetCalculator.summarize(accounts, transactions, month)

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
            account(1L, "4663", budgetRials = 5_000_000L),
            account(2L, "3489", budgetRials = 5_000_000L, active = false),
        )
        val transactions = listOf(
            tx(1_000_000L, accountId = 1L),
            tx(4_000_000L, accountId = 1L, type = TransactionType.INCOME),
            tx(4_000_000L, accountId = 1L, type = TransactionType.INTERNAL_TRANSFER),
            tx(2_000_000L, accountId = 1L, date = previousMonth),
            tx(3_000_000L, accountId = 3L),
        )

        val summary = AccountBudgetCalculator.summarize(accounts, transactions, month)

        assertEquals(1, summary.rows.size)
        assertEquals(1_000_000L, summary.totalSpentRials)
        assertEquals(20, summary.rows.single().usedPercent)
    }

    @Test
    fun `a zero or missing budget is treated as not set`() {
        val accounts = listOf(
            account(1L, "4663", budgetRials = 0L),
            account(2L, "3489"),
        )

        val summary = AccountBudgetCalculator.summarize(
            accounts,
            listOf(tx(1_000_000L, accountId = 1L), tx(2_000_000L, accountId = 2L)),
            month,
        )

        assertFalse(summary.hasBudgets)
        assertEquals(0L, summary.totalBudgetRials)
        assertEquals(0L, summary.totalSpentRials)
        assertEquals(0, summary.usedPercent)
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
