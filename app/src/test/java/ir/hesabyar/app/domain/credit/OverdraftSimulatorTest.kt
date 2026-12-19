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
                incomeRials = 20_000_000L,
                spendingBeforeIncomeRials = 15_000_000L,
                daysUntilIncome = 30,
            ),
        )

        // 10M start, 500k per day: day 20 hits zero, day 21 starts the overdraft (10 days).
        assertEquals(10, result.daysInOverdraft)
        assertEquals(-5_000_000L, result.lowestBalanceRials)
        assertEquals(5_000_000L, result.maxOverdraftRials)
        assertFalse(result.exceedsLimit)
        assertTrue(result.incomeCoversDebt)
        assertEquals(15_000_000L, result.finalBalanceRials)
    }

    @Test
    fun `a scenario deeper than the ceiling is flagged`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 5_000_000L,
                overdraftLimitRials = 10_000_000L,
                incomeRials = 20_000_000L,
                spendingBeforeIncomeRials = 25_000_000L,
                daysUntilIncome = 30,
            ),
        )

        assertTrue(result.exceedsLimit)
        assertEquals(20_000_000L, result.maxOverdraftRials)
        assertEquals(-20_000_000L, result.lowestBalanceRials)
        // Without profit/interest the 20M income clears the 20M overdraft exactly.
        assertTrue(result.incomeCoversDebt)
        assertEquals(0L, result.finalBalanceRials)
        // 5M start and ~833,334 per day: negative from day 6 through day 30.
        assertEquals(25, result.daysInOverdraft)
    }

    @Test
    fun `a zero ceiling rejects any overdraft`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 0L,
                overdraftLimitRials = 0L,
                incomeRials = 0L,
                spendingBeforeIncomeRials = 100_000L,
                daysUntilIncome = 10,
            ),
        )

        assertTrue(result.exceedsLimit)
        assertEquals(100_000L, result.maxOverdraftRials)
        assertFalse(result.incomeCoversDebt)
        assertEquals(-100_000L, result.finalBalanceRials)
    }

    @Test
    fun `negative balance plus next salary adds up instead of resetting`() {
        // Ceiling 14M, balance -7M, next salary 27M -> new balance is 20M, not 27M.
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = -7_000_000L,
                overdraftLimitRials = 14_000_000L,
                incomeRials = 27_000_000L,
                spendingBeforeIncomeRials = 0L,
                daysUntilIncome = 30,
            ),
        )

        assertEquals(-7_000_000L, result.lowestBalanceRials)
        assertEquals(7_000_000L, result.maxOverdraftRials)
        assertEquals(20_000_000L, result.finalBalanceRials)
        assertFalse(result.exceedsLimit)
        assertTrue(result.incomeCoversDebt)
    }

    @Test
    fun `no spending means no new overdraft`() {
        val result = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 3_000_000L,
                overdraftLimitRials = 5_000_000L,
                incomeRials = 10_000_000L,
                spendingBeforeIncomeRials = 0L,
                daysUntilIncome = 15,
            ),
        )

        assertEquals(3_000_000L, result.lowestBalanceRials)
        assertEquals(0L, result.maxOverdraftRials)
        assertEquals(0, result.daysInOverdraft)
        assertFalse(result.exceedsLimit)
        assertTrue(result.incomeCoversDebt)
        assertEquals(13_000_000L, result.finalBalanceRials)
    }

    @Test
    fun `days are clamped to the simulator range`() {
        val tooMany = OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = 0L,
                overdraftLimitRials = 100_000_000L,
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
                incomeRials = 0L,
                spendingBeforeIncomeRials = 900_000L,
                daysUntilIncome = 0,
            ),
        )
        assertEquals(1, tooFew.daysInOverdraft)
    }
}
