package ir.hesabyar.app.domain.model

/**
 * The three buckets of the 50/30/20 rule.
 *
 * The screen suggests a share of the month's income for each bucket, and the user records the
 * amounts they actually set aside or spend through the month. Entries are manual; categories and
 * transactions are not mapped to a bucket.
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
}
