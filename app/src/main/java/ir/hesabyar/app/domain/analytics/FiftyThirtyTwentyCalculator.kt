package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import kotlin.math.roundToInt

/** One bucket's manually recorded amount next to its recommended share of income. */
data class BucketSplit(
    val bucket: SpendingBucket,
    val recordedRials: Long,
    val recommendedRials: Long,
    /** Recorded amount as a share of income; null when there is no positive income. */
    val percentOfIncome: Int?,
) {
    /** Positive means the bucket is over its recommended share. */
    val differenceRials: Long get() = recordedRials - recommendedRials

    /** How much of the recommended share is still unrecorded; zero once it is reached. */
    val remainingRials: Long get() = (recommendedRials - recordedRials).coerceAtLeast(0L)

    val overRecommended: Boolean get() = recommendedRials > 0L && recordedRials > recommendedRials
}

/**
 * A month reduced to the three 50/30/20 buckets.
 *
 * [totalRecordedRials] is the sum of the three [splits]. It is a manual figure the user maintains
 * through the month, not a sum of transactions.
 */
data class FiftyThirtyTwentyInsight(
    val incomeRials: Long,
    val splits: List<BucketSplit>,
) {
    val hasIncome: Boolean get() = incomeRials > 0L
    val totalRecordedRials: Long get() = splits.sumOf { it.recordedRials }

    fun splitFor(bucket: SpendingBucket): BucketSplit =
        splits.first { it.bucket == bucket }
}

/**
 * Pure 50/30/20 math; no Android dependencies so it stays unit-testable.
 *
 * Income is the sum of the month's `INCOME` rows; internal transfers are a separate type and never
 * reach it. The recorded side comes from the manual bucket entries, so no category mapping or
 * expense row affects the split. Zero or negative income yields zero recommendations and null
 * percentages, while recorded amounts are still shown.
 */
object FiftyThirtyTwentyCalculator {

    fun summarize(
        monthTransactions: List<Transaction>,
        recordedByBucket: Map<SpendingBucket, Long>,
    ): FiftyThirtyTwentyInsight {
        val incomeRials = monthlyIncome(monthTransactions)
        val recommended = recommendedAmounts(incomeRials)
        val splits = SpendingBucket.entries.map { bucket ->
            val recorded = (recordedByBucket[bucket] ?: 0L).coerceAtLeast(0L)
            BucketSplit(
                bucket = bucket,
                recordedRials = recorded,
                recommendedRials = recommended.getValue(bucket),
                percentOfIncome = if (incomeRials > 0L) percentOf(recorded, incomeRials) else null,
            )
        }
        return FiftyThirtyTwentyInsight(incomeRials = incomeRials, splits = splits)
    }

    /** The month's income, ignoring expenses and internal transfers. */
    fun monthlyIncome(monthTransactions: List<Transaction>): Long =
        monthTransactions
            .asSequence()
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountRials }
            .coerceAtLeast(0L)

    /**
     * 50/30/20 of [incomeRials], with the division remainder folded into savings so the three
     * recommended amounts always add up to the income exactly.
     *
     * Zero and negative income yield three zero recommendations; the screen explains that the
     * rule needs a recorded income instead of dividing by zero.
     */
    fun recommendedAmounts(incomeRials: Long): Map<SpendingBucket, Long> {
        val income = incomeRials.coerceAtLeast(0L)
        val needs = income * SpendingBucket.NEEDS.recommendedPercent / 100L
        val wants = income * SpendingBucket.WANTS.recommendedPercent / 100L
        val savings = income - needs - wants
        return mapOf(
            SpendingBucket.NEEDS to needs,
            SpendingBucket.WANTS to wants,
            SpendingBucket.SAVINGS to savings,
        )
    }

    private fun percentOf(amountRials: Long, incomeRials: Long): Int =
        ((amountRials.toDouble() / incomeRials.toDouble()) * 100.0).roundToInt()
}
