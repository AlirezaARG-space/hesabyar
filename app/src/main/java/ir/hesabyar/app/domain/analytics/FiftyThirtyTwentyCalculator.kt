package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import kotlin.math.roundToInt

/** One bucket's actual spending next to its recommended share of income. */
data class BucketSplit(
    val bucket: SpendingBucket,
    val actualRials: Long,
    val recommendedRials: Long,
    /** Actual spending as a share of income; null when there is no positive income. */
    val percentOfIncome: Int?,
) {
    /** Positive means the bucket is over its recommended share. */
    val differenceRials: Long get() = actualRials - recommendedRials

    val overRecommended: Boolean get() = recommendedRials > 0L && actualRials > recommendedRials
}

/**
 * A month reduced to the three 50/30/20 buckets.
 *
 * [totalExpenseRials] always equals the sum of the three [splits] plus
 * [unassignedExpenseRials], so the screen can reconcile with the dashboard totals.
 */
data class FiftyThirtyTwentyInsight(
    val incomeRials: Long,
    val totalExpenseRials: Long,
    val categorizedExpenseRials: Long,
    val unassignedExpenseRials: Long,
    val unassignedCount: Int,
    val splits: List<BucketSplit>,
) {
    val hasIncome: Boolean get() = incomeRials > 0L
    val balanceRials: Long get() = incomeRials - totalExpenseRials

    fun splitFor(bucket: SpendingBucket): BucketSplit =
        splits.first { it.bucket == bucket }
}

/**
 * Pure 50/30/20 math; no Android dependencies so it stays unit-testable.
 *
 * Income is the sum of the month's `INCOME` rows. Internal transfers are not income and are
 * not expenses, so they never reach either side. Expense rows are grouped by the bucket of
 * their category; rows without a category (or with a category that has no mapping) are
 * reported as unassigned instead of being silently forced into "نیازها".
 */
object FiftyThirtyTwentyCalculator {

    fun summarize(
        monthTransactions: List<Transaction>,
        categoryBuckets: Map<Long, SpendingBucket>,
    ): FiftyThirtyTwentyInsight {
        val incomeRials = monthTransactions
            .asSequence()
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountRials }
            .coerceAtLeast(0L)

        val actualByBucket = mutableMapOf<SpendingBucket, Long>()
        var unassignedRials = 0L
        var unassignedCount = 0

        monthTransactions.asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.targetAccountId == null }
            .forEach { transaction ->
                val bucket = transaction.categoryId?.let(categoryBuckets::get)
                if (bucket == null) {
                    unassignedRials += transaction.amountRials
                    unassignedCount += 1
                } else {
                    actualByBucket[bucket] =
                        (actualByBucket[bucket] ?: 0L) + transaction.amountRials
                }
            }

        val recommended = recommendedAmounts(incomeRials)
        val splits = SpendingBucket.entries.map { bucket ->
            val actual = actualByBucket[bucket] ?: 0L
            BucketSplit(
                bucket = bucket,
                actualRials = actual,
                recommendedRials = recommended.getValue(bucket),
                percentOfIncome = if (incomeRials > 0L) percentOf(actual, incomeRials) else null,
            )
        }
        val categorizedTotal = splits.sumOf { it.actualRials }
        return FiftyThirtyTwentyInsight(
            incomeRials = incomeRials,
            totalExpenseRials = categorizedTotal + unassignedRials,
            categorizedExpenseRials = categorizedTotal,
            unassignedExpenseRials = unassignedRials,
            unassignedCount = unassignedCount,
            splits = splits,
        )
    }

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
