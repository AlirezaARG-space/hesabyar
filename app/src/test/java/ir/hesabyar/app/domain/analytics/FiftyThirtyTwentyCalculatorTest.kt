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

    private fun expense(amount: Long, targetAccountId: Long? = null) =
        Transaction(
            accountId = 1L,
            targetAccountId = targetAccountId,
            type = TransactionType.EXPENSE,
            amountRials = amount,
            timestamp = 0L,
        )

    private fun income(amount: Long) = Transaction(
        accountId = 1L,
        type = TransactionType.INCOME,
        amountRials = amount,
        timestamp = 0L,
    )

    private fun summarize(
        transactions: List<Transaction>,
        recorded: Map<SpendingBucket, Long> = emptyMap(),
    ) = FiftyThirtyTwentyCalculator.summarize(
        monthTransactions = transactions,
        recordedByBucket = recorded,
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
        val insight = summarize(
            transactions = emptyList(),
            recorded = mapOf(SpendingBucket.NEEDS to 2_000_000L),
        )

        assertFalse(insight.hasIncome)
        assertEquals(0L, insight.incomeRials)
        insight.splits.forEach { split ->
            assertEquals(0L, split.recommendedRials)
            assertNull(split.percentOfIncome)
        }
        // Manual amounts are still shown, even without income.
        assertEquals(2_000_000L, insight.splitFor(SpendingBucket.NEEDS).recordedRials)
        assertEquals(2_000_000L, insight.totalRecordedRials)
        assertFalse(insight.splitFor(SpendingBucket.NEEDS).overRecommended)
    }

    @Test
    fun `negative income is treated as no income`() {
        val insight = summarize(
            transactions = listOf(income(-500_000L)),
            recorded = mapOf(SpendingBucket.NEEDS to 100_000L),
        )

        assertEquals(0L, insight.incomeRials)
        assertFalse(insight.hasIncome)
        assertEquals(0L, insight.splitFor(SpendingBucket.NEEDS).recommendedRials)
        assertEquals(100_000L, insight.splitFor(SpendingBucket.NEEDS).recordedRials)
    }

    @Test
    fun `manual entries are split by bucket and add up`() {
        val insight = summarize(
            transactions = listOf(income(10_000_000L)),
            recorded = mapOf(
                SpendingBucket.NEEDS to 2_000_000L,
                SpendingBucket.WANTS to 1_000_000L,
                SpendingBucket.SAVINGS to 500_000L,
            ),
        )

        assertEquals(10_000_000L, insight.incomeRials)
        assertTrue(insight.hasIncome)
        assertEquals(2_000_000L, insight.splitFor(SpendingBucket.NEEDS).recordedRials)
        assertEquals(1_000_000L, insight.splitFor(SpendingBucket.WANTS).recordedRials)
        assertEquals(500_000L, insight.splitFor(SpendingBucket.SAVINGS).recordedRials)
        assertEquals(3_500_000L, insight.totalRecordedRials)
        // Percentages are measured against income, not against recorded spending.
        assertEquals(20, insight.splitFor(SpendingBucket.NEEDS).percentOfIncome)
        assertEquals(10, insight.splitFor(SpendingBucket.WANTS).percentOfIncome)
        assertEquals(5, insight.splitFor(SpendingBucket.SAVINGS).percentOfIncome)
    }

    @Test
    fun `a missing bucket defaults to zero`() {
        val insight = summarize(
            transactions = listOf(income(4_000_000L)),
            recorded = mapOf(SpendingBucket.NEEDS to 1_000_000L),
        )

        assertEquals(0L, insight.splitFor(SpendingBucket.WANTS).recordedRials)
        assertEquals(1_200_000L, insight.splitFor(SpendingBucket.WANTS).remainingRials)
        assertFalse(insight.splitFor(SpendingBucket.WANTS).overRecommended)
    }

    @Test
    fun `internal transfers never count as income`() {
        val transfer = Transaction(
            accountId = 1L,
            targetAccountId = 2L,
            type = TransactionType.INTERNAL_TRANSFER,
            amountRials = 5_000_000L,
            timestamp = 0L,
        )
        val insight = summarize(transactions = listOf(income(8_000_000L), transfer, expense(1_000_000L)))

        assertEquals(8_000_000L, insight.incomeRials)
        assertEquals(4_000_000L, insight.splitFor(SpendingBucket.NEEDS).recommendedRials)
    }

    @Test
    fun `expenses do not change the recorded side`() {
        val insight = summarize(
            transactions = listOf(income(10_000_000L), expense(6_000_000L)),
        )

        assertEquals(10_000_000L, insight.incomeRials)
        assertEquals(0L, insight.totalRecordedRials)
        assertFalse(insight.splitFor(SpendingBucket.NEEDS).overRecommended)
    }

    @Test
    fun `a bucket over its recommendation is flagged`() {
        val insight = summarize(
            transactions = listOf(income(10_000_000L)),
            recorded = mapOf(SpendingBucket.NEEDS to 6_000_000L),
        )

        val needs = insight.splitFor(SpendingBucket.NEEDS)
        assertTrue(needs.overRecommended)
        assertEquals(1_000_000L, needs.differenceRials)
        assertEquals(0L, needs.remainingRials)
        assertEquals(60, needs.percentOfIncome)
        assertFalse(insight.splitFor(SpendingBucket.WANTS).overRecommended)
    }

    @Test
    fun `negative recorded values are clamped to zero`() {
        val insight = summarize(
            transactions = listOf(income(1_000_000L)),
            recorded = mapOf(SpendingBucket.NEEDS to -50_000L),
        )

        assertEquals(0L, insight.splitFor(SpendingBucket.NEEDS).recordedRials)
        assertEquals(0L, insight.totalRecordedRials)
    }
}
