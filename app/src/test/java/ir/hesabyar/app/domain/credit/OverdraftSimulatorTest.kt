package ir.hesabyar.app.domain.credit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverdraftSimulatorTest {

    @Test
    fun `spending before income within the ceiling stays allowed and income clears the balance`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 10_000_000L,
                overdraftLimitRials = 20_000_000L,
                annualRateBps = 2400,
                incomeRials = 20_000_000L,
                spendingBeforeIncomeRials = 15_000_000L,
                daysUntilIncome = 30,
            ),
        )

        // 10M start, 500k per day: day 20 hits zero, day 21 starts the overdraft (10 days).
        assertEquals(10, result.daysInOverdraft)
        assertTrue(result.lowestBalanceRials < -5_000_000L)
        assertEquals(-result.lowestBalanceRials, result.maxOverdraftRials)
        assertTrue(result.overdraftInterestRials > 0L)
        assertFalse(result.exceedsLimit)
        assertTrue(result.incomeCoversDebt)
        assertEquals(
            result.lowestBalanceRials + 20_000_000L,
            result.finalBalanceRials,
        )
    }

    @Test
    fun `a scenario deeper than the ceiling is flagged`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 5_000_000L,
                overdraftLimitRials = 10_000_000L,
                annualRateBps = 2400,
                incomeRials = 20_000_000L,
                spendingBeforeIncomeRials = 25_000_000L,
                daysUntilIncome = 30,
            ),
        )

        assertTrue(result.exceedsLimit)
        assertTrue(result.maxOverdraftRials > 10_000_000L)
        // Interest keeps the debt slightly above 20M after the 20M income arrives.
        assertFalse(result.incomeCoversDebt)
        assertTrue(result.finalBalanceRials < 0L)
        // 5M start and ~833,334 per day: negative from day 6 through day 30.
        assertEquals(25, result.daysInOverdraft)
    }

    @Test
    fun `a zero ceiling rejects any overdraft`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 0L,
                overdraftLimitRials = 0L,
                annualRateBps = 2400,
                incomeRials = 0L,
                spendingBeforeIncomeRials = 100_000L,
                daysUntilIncome = 10,
            ),
        )

        assertTrue(result.exceedsLimit)
        assertTrue(result.overdraftInterestRials > 0L)
        assertFalse(result.incomeCoversDebt)
    }

    @Test
    fun `no spending means no overdraft and no interest`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 3_000_000L,
                overdraftLimitRials = 5_000_000L,
                annualRateBps = 2400,
                incomeRials = 10_000_000L,
                spendingBeforeIncomeRials = 0L,
                daysUntilIncome = 15,
            ),
        )

        assertEquals(3_000_000L, result.lowestBalanceRials)
        assertEquals(0L, result.maxOverdraftRials)
        assertEquals(0L, result.overdraftInterestRials)
        assertEquals(0, result.daysInOverdraft)
        assertFalse(result.exceedsLimit)
        assertTrue(result.incomeCoversDebt)
        assertEquals(13_000_000L, result.finalBalanceRials)
    }

    @Test
    fun `zero rate accrues no interest`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 0L,
                overdraftLimitRials = 5_000_000L,
                annualRateBps = 0,
                incomeRials = 1_000_000L,
                spendingBeforeIncomeRials = 1_000_000L,
                daysUntilIncome = 10,
            ),
        )

        assertEquals(0L, result.overdraftInterestRials)
        assertEquals(-1_000_000L, result.lowestBalanceRials)
        assertEquals(0L, result.finalBalanceRials)
        assertTrue(result.incomeCoversDebt)
        assertFalse(result.exceedsLimit)
    }

    @Test
    fun `days are clamped to the simulator range`() {
        val tooMany = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 0L,
                overdraftLimitRials = 100_000_000L,
                annualRateBps = 2400,
                incomeRials = 0L,
                spendingBeforeIncomeRials = 900_000L,
                daysUntilIncome = 500,
            ),
        )
        assertEquals(OverdraftSimulator.MAX_DAYS, tooMany.daysInOverdraft)

        val tooFew = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 0L,
                overdraftLimitRials = 100_000_000L,
                annualRateBps = 2400,
                incomeRials = 0L,
                spendingBeforeIncomeRials = 900_000L,
                daysUntilIncome = 0,
            ),
        )
        assertEquals(1, tooFew.daysInOverdraft)
    }

    @Test
    fun `a higher rate never lowers the simulated debt`() {
        fun lowest(rateBps: Int) = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 1_000_000L,
                overdraftLimitRials = 50_000_000L,
                annualRateBps = rateBps,
                incomeRials = 5_000_000L,
                spendingBeforeIncomeRials = 10_000_000L,
                daysUntilIncome = 30,
            ),
        ).lowestBalanceRials

        assertTrue(lowest(3000) <= lowest(2400))
        assertTrue(lowest(2400) <= lowest(0))
    }
}
