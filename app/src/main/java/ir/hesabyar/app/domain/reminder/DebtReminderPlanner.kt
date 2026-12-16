package ir.hesabyar.app.domain.reminder

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.util.JalaliDate
import java.time.temporal.ChronoUnit

/** One active due-dated debt whose reminder should be posted today. */
data class DebtReminderAlert(
    val debtId: Long,
    val title: String,
    val dueDate: JalaliDate,
    /** 0 means today, 1..3 means that many days remain. */
    val daysLeft: Long,
    /** "<debtId>:<dueTimestamp>"; stored after posting so the reminder is sent once. */
    val key: String,
)

data class DebtReminderEvaluation(
    val alerts: List<DebtReminderAlert>,
    val keysToMark: Set<String>,
)

/**
 * Pure rule for debt due-date reminders.
 *
 * A reminder belongs to an **active** (not fully paid) **due-dated** debt whose Jalali due date is
 * today or within the next [REMINDER_WINDOW_DAYS] days. Continuous debts have no deadline and
 * settled debts need no nudge, so both are ignored. Each debt's reminder is posted once per due
 * date: including the due timestamp in the key means editing the due date schedules a fresh
 * reminder, while a restart or a second check on the same day stays quiet.
 */
object DebtReminderPlanner {

    const val REMINDER_WINDOW_DAYS = 3L

    fun key(debtId: Long, dueTimestamp: Long): String = "$debtId:$dueTimestamp"

    fun evaluate(
        debts: List<Debt>,
        today: JalaliDate = JalaliDate.today(),
        notifiedKeys: Set<String> = emptySet(),
    ): DebtReminderEvaluation {
        val alerts = mutableListOf<DebtReminderAlert>()
        val keys = mutableSetOf<String>()
        debts.asSequence()
            .filter { !it.isContinuous && it.dueTimestamp != null }
            .forEach { debt ->
                val total = debt.totalAmountRials.coerceAtLeast(0L)
                val paid = debt.paidAmountRials.coerceIn(0L, total)
                if (total - paid <= 0L) return@forEach
                val dueTimestamp = debt.dueTimestamp ?: return@forEach
                val dueDate = JalaliDate.fromEpochMillis(dueTimestamp)
                val daysLeft = ChronoUnit.DAYS.between(
                    today.toLocalDate(),
                    dueDate.toLocalDate(),
                )
                if (daysLeft !in 0..REMINDER_WINDOW_DAYS) return@forEach
                val key = key(debt.id, dueTimestamp)
                if (key in notifiedKeys) return@forEach
                keys += key
                alerts += DebtReminderAlert(
                    debtId = debt.id,
                    title = debt.title,
                    dueDate = dueDate,
                    daysLeft = daysLeft,
                    key = key,
                )
            }
        return DebtReminderEvaluation(
            alerts = alerts.sortedWith(compareBy({ it.daysLeft }, { it.debtId })),
            keysToMark = keys,
        )
    }
}
