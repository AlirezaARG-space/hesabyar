package ir.hesabyar.app.domain.model

/**
 * The three buckets of the 50/30/20 rule.
 *
 * Every expense category is mapped to exactly one bucket (or left unmapped). The percentages
 * are the recommended share of **income**, not of spending; see
 * `FiftyThirtyTwentyCalculator` for how a month is compared with them.
 */
enum class SpendingBucket(
    val labelFa: String,
    val recommendedPercent: Int,
    val explanationFa: String,
) {
    NEEDS(
        labelFa = "نیازها",
        recommendedPercent = 50,
        explanationFa = "خوراک، مسکن، قبوض، سلامت و رفت‌وآمد",
    ),
    WANTS(
        labelFa = "خواسته‌ها",
        recommendedPercent = 30,
        explanationFa = "خرید، سرگرمی، سفر و هدیه",
    ),
    SAVINGS(
        labelFa = "پس‌انداز و بدهی",
        recommendedPercent = 20,
        explanationFa = "پس‌انداز، سرمایه‌گذاری و بازپرداخت بدهی",
    ),
    ;

    companion object {
        /**
         * Best-effort default for the built-in Persian category names.
         *
         * Only used when the category is first created (fresh install) or when the 5→6
         * migration backfills categories that already exist. `null` means the user has not
         * classified the category yet; its spending is reported separately instead of being
         * forced into a bucket.
         */
        fun defaultFor(categoryName: String, type: TransactionType): SpendingBucket? {
            if (type != TransactionType.EXPENSE) return null
            return when (categoryName.trim()) {
                "خوراک", "حمل‌ونقل", "قبوض", "سلامت", "آموزش" -> NEEDS
                "خرید", "سرگرمی", "سفر", "هدیه" -> WANTS
                "پس‌انداز", "پس‌انداز و بدهی" -> SAVINGS
                else -> null
            }
        }
    }
}
