package ir.hesabyar.app.domain.model

/**
 * One manual amount the user added to a 50/30/20 bucket during a Jalali month.
 *
 * Entries are never edited in place; the month's bucket total is the sum of its entries, so the
 * user can add a little several times through the month and still see one running figure.
 */
data class BucketEntry(
    val id: Long = 0L,
    val year: Int,
    val month: Int,
    val bucket: SpendingBucket,
    val amountRials: Long,
    val createdAt: Long = 0L,
)
