package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.util.JalaliDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** One savings goal plus the derived numbers the UI needs. */
data class SavingsGoalStatus(
    val goal: SavingsGoal,
    /** Never negative: an over-filled goal is "done", not "minus remaining". */
    val remainingRials: Long,
    /** Real percentage; an over-filled goal can report more than 100. */
    val progressPercent: Int,
    /** Days until the deadline, or null when the goal has no deadline. */
    val daysLeft: Long?,
    /** How much to put aside each week to hit the deadline; null without a usable deadline. */
    val weeklySuggestionRials: Long?,
) {
    val isComplete: Boolean get() = remainingRials <= 0L
    val isOverdue: Boolean get() = dayIsPast && !isComplete

    private val dayIsPast: Boolean get() = daysLeft != null && daysLeft < 0L
}

/** Combined numbers for every savings goal, used by the dashboard card. */
data class SavingsSummary(
    val goalCount: Int = 0,
    val totalTargetRials: Long = 0L,
    val totalSavedRials: Long = 0L,
) {
    val hasGoals: Boolean get() = goalCount > 0
    val remainingRials: Long get() = (totalTargetRials - totalSavedRials).coerceAtLeast(0L)
    val progressFraction: Float
        get() = if (totalTargetRials <= 0L) {
            0f
        } else {
            (totalSavedRials.toDouble() / totalTargetRials.toDouble()).toFloat().coerceIn(0f, 1f)
        }
    val progressPercent: Int
        get() = if (totalTargetRials <= 0L) {
            0
        } else {
            ((totalSavedRials.toDouble() / totalTargetRials.toDouble()) * 100.0).roundToInt()
        }
}

/**
 * Pure savings-goal math: progress, remaining amount, days left and a weekly saving hint.
 *
 * The weekly suggestion spreads the remaining amount over the whole weeks left, rounding up so
 * the user is never short. A goal without a deadline, or with a deadline that already passed,
 * gets no weekly number: there is no future schedule to spread the money across.
 */
object SavingsGoalCalculator {

    fun status(goal: SavingsGoal, today: JalaliDate = JalaliDate.today()): SavingsGoalStatus {
        val remaining = (goal.targetAmountRials - goal.currentAmountRials).coerceAtLeast(0L)
        val daysLeft = goal.deadlineTimestamp?.let { deadline ->
            ChronoUnit.DAYS.between(
                today.toLocalDate(),
                JalaliDate.fromEpochMillis(deadline).toLocalDate(),
            )
        }
        return SavingsGoalStatus(
            goal = goal,
            remainingRials = remaining,
            progressPercent = progressPercent(goal),
            daysLeft = daysLeft,
            weeklySuggestionRials = weeklySuggestion(remaining, daysLeft),
        )
    }

    fun statuses(goals: List<SavingsGoal>, today: JalaliDate = JalaliDate.today()): List<SavingsGoalStatus> =
        goals.map { status(it, today) }

    fun summarize(goals: List<SavingsGoal>): SavingsSummary = SavingsSummary(
        goalCount = goals.size,
        totalTargetRials = goals.sumOf { it.targetAmountRials.coerceAtLeast(0L) },
        totalSavedRials = goals.sumOf { it.currentAmountRials.coerceAtLeast(0L) },
    )

    /** 0..∞; the progress bar clamps, the label can show more than 100%. */
    fun progressPercent(goal: SavingsGoal): Int =
        if (goal.targetAmountRials <= 0L) {
            0
        } else {
            ((goal.currentAmountRials.toDouble() / goal.targetAmountRials.toDouble()) * 100.0).roundToInt()
        }

    /**
     * [remaining] divided by the number of whole weeks until [daysLeft], rounded up.
     * Null when there is nothing left to save, no deadline, or the deadline is today/past.
     */
    fun weeklySuggestion(remaining: Long, daysLeft: Long?): Long? {
        if (remaining <= 0L || daysLeft == null || daysLeft <= 0L) return null
        val weeks = ((daysLeft - 1L) / 7L) + 1L
        return ((remaining + weeks - 1L) / weeks)
    }
}
