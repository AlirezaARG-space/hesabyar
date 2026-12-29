package ir.hesabyar.app.domain.model

data class SavingsGoal(
    val id: Long = 0L,
    val title: String,
    val targetAmountRials: Long,
    val currentAmountRials: Long = 0L,
    val deadlineTimestamp: Long? = null
) {
    val progress: Float
        get() = if (targetAmountRials <= 0L) {
            0f
        } else {
            (currentAmountRials.toFloat() / targetAmountRials.toFloat()).coerceIn(0f, 1f)
        }
}
