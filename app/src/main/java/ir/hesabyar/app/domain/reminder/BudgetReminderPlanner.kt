package ir.hesabyar.app.domain.reminder

import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate

/** What the end-of-month check concluded, so the worker stays a thin Android shell. */
data class BudgetReminderDecision(
    val shouldNotify: Boolean,
    val nextMonth: JalaliDate,
    val nextMonthKey: String,
)

/**
 * Pure rule for the "plan next month's budget" reminder.
 *
 * The reminder belongs to the last days of a Jalali month: if the upcoming month has no budget
 * for any account, and no reminder was posted for that upcoming month yet, notify once. Keeping
 * the last key in preferences makes the daily worker idempotent.
 */
object BudgetReminderPlanner {

    /** The reminder may appear on each of the final [REMINDER_WINDOW_DAYS] days of a month. */
    const val REMINDER_WINDOW_DAYS = 3

    fun nextMonth(today: JalaliDate): JalaliDate =
        if (today.month == 12) {
            JalaliDate(today.year + 1, 1, 1)
        } else {
            JalaliDate(today.year, today.month + 1, 1)
        }

    /** True on the last days of the month, when next month is about to start. */
    fun isReminderWindow(today: JalaliDate): Boolean {
        val remainingDays = JalaliCalendar.daysInMonth(today.year, today.month) - today.day
        return remainingDays in 0 until REMINDER_WINDOW_DAYS
    }

    fun monthKey(month: JalaliDate): String = "${month.year}-${month.month}"

    fun decide(
        today: JalaliDate,
        hasActiveAccounts: Boolean,
        nextMonthHasBudget: Boolean,
        lastNotifiedMonthKey: String?,
    ): BudgetReminderDecision {
        val next = nextMonth(today)
        val key = monthKey(next)
        val shouldNotify = hasActiveAccounts &&
            isReminderWindow(today) &&
            !nextMonthHasBudget &&
            lastNotifiedMonthKey != key
        return BudgetReminderDecision(
            shouldNotify = shouldNotify,
            nextMonth = next,
            nextMonthKey = key,
        )
    }
}
