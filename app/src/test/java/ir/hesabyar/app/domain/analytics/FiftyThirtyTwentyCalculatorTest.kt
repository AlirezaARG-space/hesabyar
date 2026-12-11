package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FiftyThirtyTwentyCalculatorTest {

    private fun expense(amount: Long, categoryId: Long? = null, targetAccountId: Long? = null) =
        Transaction(
            accountId = 1L,
            targetAccountId = targetAccountId,
            type = TransactionType.EXPENSE,
            amountRials = amount,
            categoryId = categoryId,
            timestamp = 0L,
        )

    private fun income(amount: Long) = Transaction(
        accountId = 1L,
        type = TransactionType.INCOME,
        amountRials = amount,
        timestamp = 0L,
    )

    @Test
    fun `recommendations are fifty thirty twenty of income`() {
        val recommended = FiftyThirtyTwentyCalculator.recommendedAmounts(10_000_000L)

        assertEquals(5_000_000L, recommended.getValue(SpendingBucket.NEEDS))
        assertEquals(3_000_000L, recommended.getValue(SpendingBucket.WANTS))
        assertEquals(2_000_000L, recommended.getValue(SpendingBucket.SAVINGS))
        assertEquals(10_000_000L, recommended.values.sum())
    }

    @Test
    fun `division remainder is folded into savings so recommendations add up`() {
        val recommended = FiftyThirtyTwentyCalculator.recommendedAmounts(101L)

        assertEquals(50L, recommended.getValue(SpendingBucket.NEEDS))
        assertEquals(30L, recommended.getValue(SpendingBucket.WANTS))
        assertEquals(21L, recommended.getValue(SpendingBucket.SAVINGS))
        assertEquals(101L, recommended.values.sum())
    }

    @Test
    fun `zero income yields zero recommendations and no percentages`() {
        val insight = FiftyThirtyTwentyCalculator.summarize(
            monthTransactions = listOf(expense(2_000_000L, categoryId = 1L)),
            categoryBuckets = mapOf(1L to SpendingBucket.NEEDS),
        )

        assertFalse(insight.hasIncome)
        assertEquals(0L, insight.incomeRials)
        insight.splits.forEach { split ->
            assertEquals(0L, split.recommendedRials)
            assertNull(split.percentOfIncome)
        }
        // Actual spending is still reported for reconciliation.
        assertEquals(2_000_000L, insight.totalExpenseRials)
        assertFalse(insight.splitFor(SpendingBucket.NEEDS).overRecommended)
    }

    @Test
    fun `negative income is treated as no income`() {
        val insight = FiftyThirtyTwentyCalculator.summarize(
            monthTransactions = listOf(income(-500_000L), expense(100_000L, categoryId = 1L)),
            categoryBuckets = mapOf(1L to SpendingBucket.NEEDS),
        )

        assertEquals(0L, insight.incomeRials)
        assertFalse(insight.hasIncome)
        assertEquals(0L, insight.splitFor(SpendingBucket.NEEDS).recommendedRials)
        assertEquals(100_000L, insight.splitFor(SpendingBucket.NEEDS).actualRials)
    }

    @Test
    fun `categorized spend is split and uncategorized spend is reported separately`() {
        val insight = FiftyThirtyTwentyCalculator.summarize(
            monthTransactions = listOf(
                income(10_000_000L),
                expense(2_000_000L, categoryId = 1L),
                expense(1_000_000L, categoryId = 2L),
                expense(3_000_000L, categoryId = null),
                expense(400_000L, categoryId = 99L),
            ),
            categoryBuckets = mapOf(
                1L to SpendingBucket.NEEDS,
                2L to SpendingBucket.WANTS,
            ),
        )

        assertEquals(10_000_000L, insight.incomeRials)
        assertTrue(insight.hasIncome)
        assertEquals(2_000_000L, insight.splitFor(SpendingBucket.NEEDS).actualRials)
        assertEquals(1_000_000L, insight.splitFor(SpendingBucket.WANTS).actualRials)
        assertEquals(0L, insight.splitFor(SpendingBucket.SAVINGS).actualRials)
        assertEquals(3_000_000L, insight.categorizedExpenseRials)
        assertEquals(3_400_000L, insight.unassignedExpenseRials)
        assertEquals(2, insight.unassignedCount)
        assertEquals(6_400_000L, insight.totalExpenseRials)
        // Percentages are measured against income, not against spending.
        assertEquals(20, insight.splitFor(SpendingBucket.NEEDS).percentOfIncome)
        assertEquals(10, insight.splitFor(SpendingBucket.WANTS).percentOfIncome)
        assertEquals(0, insight.splitFor(SpendingBucket.SAVINGS).percentOfIncome)
        assertEquals(6_400_000L, insight.totalExpenseRials)
        assertEquals(3_600_000L, insight.balanceRials)
    }

    @Test
    fun `internal transfers never count as income or expense`() {
        val transfer = Transaction(
            accountId = 1L,
            targetAccountId = 2L,
            type = TransactionType.INTERNAL_TRANSFER,
            amountRials = 5_000_000L,
            categoryId = 1L,
            timestamp = 0L,
        )
        val insight = FiftyThirtyTwentyCalculator.summarize(
            monthTransactions = listOf(income(8_000_000L), transfer, expense(1_000_000L, 1L)),
            categoryBuckets = mapOf(1L to SpendingBucket.NEEDS),
        )

        assertEquals(8_000_000L, insight.incomeRials)
        assertEquals(1_000_000L, insight.totalExpenseRials)
        assertEquals(1_000_000L, insight.splitFor(SpendingBucket.NEEDS).actualRials)
    }

    @Test
    fun `an expense carrying a target account is ignored defensively`() {
        val insight = FiftyThirtyTwentyCalculator.summarize(
            monthTransactions = listOf(expense(700_000L, categoryId = 1L, targetAccountId = 2L)),
            categoryBuckets = mapOf(1L to SpendingBucket.NEEDS),
        )

        assertEquals(0L, insight.totalExpenseRials)
        assertEquals(0L, insight.splitFor(SpendingBucket.NEEDS).actualRials)
    }

    @Test
    fun `a bucket over its recommendation is flagged`() {
        val insight = FiftyThirtyTwentyCalculator.summarize(
            monthTransactions = listOf(
                income(10_000_000L),
                expense(6_000_000L, categoryId = 1L),
            ),
            categoryBuckets = mapOf(1L to SpendingBucket.NEEDS),
        )

        val needs = insight.splitFor(SpendingBucket.NEEDS)
        assertTrue(needs.overRecommended)
        assertEquals(1_000_000L, needs.differenceRials)
        assertEquals(60, needs.percentOfIncome)
        assertFalse(insight.splitFor(SpendingBucket.WANTS).overRecommended)
    }
}
