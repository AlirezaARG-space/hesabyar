package ir.hesabyar.app.domain.reminder

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetThresholdPlannerTest {

    private val azar = JalaliDate(1405, 9, 1)
    private val mehr = JalaliDate(1405, 7, 1)
    private val budgetRials = 1_000_000L

    private fun account(
        id: Long = 1L,
        bankName: String = "بانک ملی ایران",
        cardNumber: String = "6037991234565127",
        isActive: Boolean = true,
    ) = Account(
        id = id,
        bankName = bankName,
        cardNumber = cardNumber,
        colorHex = "#00897B",
        isActive = isActive,
    )

    private fun budget(
        accountId: Long = 1L,
        month: JalaliDate = azar,
        budgetRials: Long = this.budgetRials,
    ) = AccountBudget(
        accountId = accountId,
        year = month.year,
        month = month.month,
        budgetRials = budgetRials,
    )

    private fun evaluate(
        month: JalaliDate = azar,
        accounts: List<Account> = listOf(account()),
        budgets: List<AccountBudget> = listOf(budget()),
        spent: Map<Long, Long> = emptyMap(),
        notified: Set<String> = emptySet(),
    ) = BudgetThresholdPlanner.evaluate(
        month = month,
        accounts = accounts,
        budgets = budgets,
        spentByAccount = spent,
        reachedKeysAlreadyNotified = notified,
    )

    @Test
    fun `just below eighty percent produces nothing`() {
        val result = evaluate(spent = mapOf(1L to 799_999L))

        assertTrue(result.alerts.isEmpty())
        assertTrue(result.reachedKeys.isEmpty())
    }

    @Test
    fun `exactly eighty percent posts the first alert`() {
        val result = evaluate(spent = mapOf(1L to 800_000L))

        assertEquals(1, result.alerts.size)
        val alert = result.alerts.single()
        assertEquals(1L, alert.accountId)
        assertEquals(BudgetThreshold.EIGHTY, alert.threshold)
        assertEquals("1405-9", alert.monthKey)
        assertEquals(azar, alert.month)
        assertEquals("بانک ملی ایران ۵۱۲۷", alert.accountLabel)
        assertEquals(setOf("1405-9:1:80"), result.reachedKeys)
    }

    @Test
    fun `between eighty and a hundred percent only the eighty key is reached`() {
        val result = evaluate(spent = mapOf(1L to 999_999L))

        assertEquals(BudgetThreshold.EIGHTY, result.alerts.single().threshold)
        assertEquals(setOf("1405-9:1:80"), result.reachedKeys)
    }

    @Test
    fun `reaching the full budget reports both keys and only the hundred alert`() {
        val result = evaluate(spent = mapOf(1L to 1_000_000L))

        assertEquals(BudgetThreshold.HUNDRED, result.alerts.single().threshold)
        assertEquals(setOf("1405-9:1:80", "1405-9:1:100"), result.reachedKeys)
    }

    @Test
    fun `a single large expense jumping over the budget skips the eighty alert`() {
        val result = evaluate(spent = mapOf(1L to 1_500_000L))

        assertEquals(BudgetThreshold.HUNDRED, result.alerts.single().threshold)
        assertEquals(setOf("1405-9:1:80", "1405-9:1:100"), result.reachedKeys)
    }

    @Test
    fun `eighty percent is not repeated once announced`() {
        val result = evaluate(
            spent = mapOf(1L to 850_000L),
            notified = setOf("1405-9:1:80"),
        )

        assertTrue(result.alerts.isEmpty())
        // The key is still reported as reached so the caller keeps it persisted.
        assertEquals(setOf("1405-9:1:80"), result.reachedKeys)
    }

    @Test
    fun `crossing a hundred after eighty already announced posts only the hundred alert`() {
        val result = evaluate(
            spent = mapOf(1L to 1_100_000L),
            notified = setOf("1405-9:1:80"),
        )

        assertEquals(BudgetThreshold.HUNDRED, result.alerts.single().threshold)
        assertEquals(setOf("1405-9:1:80", "1405-9:1:100"), result.reachedKeys)
    }

    @Test
    fun `nothing is repeated after both thresholds were announced`() {
        val result = evaluate(
            spent = mapOf(1L to 1_100_000L),
            notified = setOf("1405-9:1:80", "1405-9:1:100"),
        )

        assertTrue(result.alerts.isEmpty())
    }

    @Test
    fun `a new month starts with fresh keys`() {
        // Both thresholds were announced in Mehr for the (then) budget; Azar is a new month.
        val result = evaluate(
            month = azar,
            budgets = listOf(budget(month = azar)),
            spent = mapOf(1L to 850_000L),
            notified = setOf("1405-7:1:80", "1405-7:1:100"),
        )

        assertEquals(BudgetThreshold.EIGHTY, result.alerts.single().threshold)
        assertEquals(setOf("1405-9:1:80"), result.reachedKeys)
        assertFalse(result.reachedKeys.contains("1405-7:1:80"))
    }

    @Test
    fun `inactive accounts and other months are ignored`() {
        val inactive = evaluate(
            accounts = listOf(account(isActive = false)),
            spent = mapOf(1L to 2_000_000L),
        )
        assertTrue(inactive.alerts.isEmpty())
        assertTrue(inactive.reachedKeys.isEmpty())

        val nextMonthBudget = evaluate(
            month = azar,
            budgets = listOf(budget(month = mehr)),
            spent = mapOf(1L to 2_000_000L),
        )
        assertTrue(nextMonthBudget.alerts.isEmpty())
        assertTrue(nextMonthBudget.reachedKeys.isEmpty())

        val zeroBudget = evaluate(
            budgets = listOf(budget(budgetRials = 0L)),
            spent = mapOf(1L to 2_000_000L),
        )
        assertTrue(zeroBudget.alerts.isEmpty())

        val notInBudget = evaluate(
            accounts = listOf(account(id = 1L), account(id = 2L, cardNumber = "0000000000001111")),
            spent = mapOf(2L to 5_000_000L),
        )
        assertTrue(notInBudget.alerts.isEmpty())
    }

    @Test
    fun `two accounts crossing in the same evaluation both alert`() {
        val result = evaluate(
            accounts = listOf(
                account(id = 1L, cardNumber = "6037991234565127"),
                account(id = 2L, bankName = "بانک ملت", cardNumber = "6104330000003489"),
            ),
            budgets = listOf(budget(accountId = 1L), budget(accountId = 2L)),
            spent = mapOf(1L to 800_000L, 2L to 1_200_000L),
        )

        assertEquals(2, result.alerts.size)
        assertEquals(BudgetThreshold.EIGHTY, result.alerts.first { it.accountId == 1L }.threshold)
        assertEquals(BudgetThreshold.HUNDRED, result.alerts.first { it.accountId == 2L }.threshold)
        assertEquals("بانک ملت ۳۴۸۹", result.alerts.first { it.accountId == 2L }.accountLabel)
        assertEquals(
            setOf("1405-9:1:80", "1405-9:2:80", "1405-9:2:100"),
            result.reachedKeys,
        )
    }

    @Test
    fun `zero or missing spending is never a threshold`() {
        val result = evaluate(spent = emptyMap())
        assertTrue(result.alerts.isEmpty())
        assertTrue(result.reachedKeys.isEmpty())
    }
}
