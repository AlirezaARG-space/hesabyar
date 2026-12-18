package ir.hesabyar.app.domain.credit

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.IncomeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverdraftPolicyTest {

    private fun account(
        type: AccountType = AccountType.CURRENT,
        balance: Long = 0L,
        limit: Long = 0L,
    ) = Account(
        id = 1L,
        bankName = "بانک ملی ایران",
        cardNumber = "6037991234567890",
        colorHex = "#B71C1C",
        balanceRials = balance,
        accountType = type,
        overdraftLimitRials = limit,
    )

    @Test
    fun `suggested ceiling is three months of fixed salary`() {
        assertEquals(600_000_000L, OverdraftPolicy.suggestedLimitRials(IncomeType.FIXED_SALARY, 200_000_000L))
        assertEquals("3", OverdraftPolicy.suggestionFactorFa(IncomeType.FIXED_SALARY).substringBefore(' '))
    }

    @Test
    fun `suggested ceiling is one month of flexible income`() {
        assertEquals(150_000_000L, OverdraftPolicy.suggestedLimitRials(IncomeType.FLEXIBLE, 150_000_000L))
    }

    @Test
    fun `no suggestion without a positive income or type`() {
        assertEquals(0L, OverdraftPolicy.suggestedLimitRials(null, 200_000_000L))
        assertEquals(0L, OverdraftPolicy.suggestedLimitRials(IncomeType.FIXED_SALARY, 0L))
        assertEquals(0L, OverdraftPolicy.suggestedLimitRials(IncomeType.FLEXIBLE, -5L))
        assertTrue(OverdraftPolicy.suggestionFactorFa(null).isEmpty())
    }

    @Test
    fun `suggested ceiling saturates instead of overflowing`() {
        assertEquals(
            Long.MAX_VALUE,
            OverdraftPolicy.suggestedLimitRials(IncomeType.FIXED_SALARY, Long.MAX_VALUE),
        )
        assertEquals(
            Long.MAX_VALUE,
            OverdraftPolicy.suggestedLimitRials(IncomeType.FLEXIBLE, Long.MAX_VALUE),
        )
    }

    @Test
    fun `current account may go negative only within its ceiling`() {
        val withCredit = account(balance = 5_000_000L, limit = 10_000_000L)
        assertNull(OverdraftPolicy.violationMessage(withCredit, 4_999_999L))
        assertNull(OverdraftPolicy.violationMessage(withCredit, 0L))
        assertNull(OverdraftPolicy.violationMessage(withCredit, -10_000_000L))
        assertNotNull(OverdraftPolicy.violationMessage(withCredit, -10_000_001L))
    }

    @Test
    fun `current account without a ceiling rejects any overdraft`() {
        val noCredit = account(balance = 1_000_000L, limit = 0L)
        assertNull(OverdraftPolicy.violationMessage(noCredit, 0L))
        val message = OverdraftPolicy.violationMessage(noCredit, -1L)
        assertNotNull(message)
        assertTrue(message!!.contains("سقف"))
    }

    @Test
    fun `short-term and qarz accounts never allow a negative balance`() {
        for (type in listOf(AccountType.SHORT_TERM, AccountType.QARZ_AL_HASANEH)) {
            val nonCurrent = account(type = type, balance = 1_000_000L, limit = 50_000_000L)
            assertNull(OverdraftPolicy.violationMessage(nonCurrent, 0L))
            assertNotNull(OverdraftPolicy.violationMessage(nonCurrent, -1L))
            assertEquals(0L, OverdraftPolicy.availableSpendRials(nonCurrent) - 1_000_000L)
        }
    }

    @Test
    fun `spendable amount adds the ceiling only on current accounts`() {
        assertEquals(
            15_000_000L,
            OverdraftPolicy.availableSpendRials(account(balance = 5_000_000L, limit = 10_000_000L)),
        )
        // Already beyond the ceiling: nothing more can be spent.
        assertEquals(
            0L,
            OverdraftPolicy.availableSpendRials(account(balance = -15_000_000L, limit = 10_000_000L)),
        )
        assertEquals(
            0L,
            OverdraftPolicy.availableSpendRials(
                account(type = AccountType.SHORT_TERM, balance = -1L, limit = 10_000_000L),
            ),
        )
        assertEquals(0L, OverdraftPolicy.overdraftDebtRials(5_000_000L))
        assertEquals(5_000_000L, OverdraftPolicy.overdraftDebtRials(-5_000_000L))
    }

    @Test
    fun `daily overdraft profit uses basis points rounded half up`() {
        // 1,000,000 * 2400 / (10000 * 365) = 657.53... -> 658 Rials per day
        assertEquals(658L, OverdraftPolicy.dailyInterestRials(1_000_000L, 2400))
        assertEquals(0L, OverdraftPolicy.dailyInterestRials(0L, 2400))
        assertEquals(0L, OverdraftPolicy.dailyInterestRials(1_000_000L, 0))
        assertEquals(0L, OverdraftPolicy.dailyInterestRials(-1_000_000L, 2400))
        assertEquals(27_397L, OverdraftPolicy.dailyInterestRials(1_000_000_000L, 100))
    }

    @Test
    fun `parses Persian and Latin percentage input`() {
        assertEquals(2400, OverdraftPolicy.parseRateBps("24"))
        assertEquals(2400, OverdraftPolicy.parseRateBps("24."))
        assertEquals(2450, OverdraftPolicy.parseRateBps("24.5"))
        assertEquals(2450, OverdraftPolicy.parseRateBps("24.50"))
        assertEquals(2400, OverdraftPolicy.parseRateBps(" ۲۴ "))
        assertEquals(2475, OverdraftPolicy.parseRateBps("۲۴٫۷۵"))
        assertEquals(0, OverdraftPolicy.parseRateBps("0"))
        assertEquals(10_000, OverdraftPolicy.parseRateBps("100"))
        assertNull(OverdraftPolicy.parseRateBps("100.01"))
        assertNull(OverdraftPolicy.parseRateBps("101"))
        assertNull(OverdraftPolicy.parseRateBps("24.999"))
        assertNull(OverdraftPolicy.parseRateBps("12.3.4"))
        assertNull(OverdraftPolicy.parseRateBps("abc"))
        assertNull(OverdraftPolicy.parseRateBps(""))
        assertNull(OverdraftPolicy.parseRateBps("-5"))
    }

    @Test
    fun `formats basis points back to an editable percentage`() {
        assertEquals("24", OverdraftPolicy.formatRatePercent(2400))
        assertEquals("24.5", OverdraftPolicy.formatRatePercent(2450))
        assertEquals("24.25", OverdraftPolicy.formatRatePercent(2425))
        assertEquals("0", OverdraftPolicy.formatRatePercent(0))
        assertEquals("100", OverdraftPolicy.formatRatePercent(10_000))
        assertEquals("0", OverdraftPolicy.formatRatePercent(-10))
    }

    @Test
    fun `rate filter keeps digits and a single decimal point`() {
        assertEquals("24.5", OverdraftPolicy.filterRateInput("24.5abc"))
        assertEquals("24.5", OverdraftPolicy.filterRateInput("24..5"))
        assertEquals("24.5", OverdraftPolicy.filterRateInput(".24.5"))
        assertEquals("24.51", OverdraftPolicy.filterRateInput("24.5.1"))
        assertEquals("24", OverdraftPolicy.filterRateInput("۲۴"))
        assertEquals("", OverdraftPolicy.filterRateInput(""))
    }
}
