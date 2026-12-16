package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.util.JalaliDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** One debt plus the derived numbers the UI needs. */
data class DebtStatus(
    val debt: Debt,
    /** Never negative: a fully settled debt has nothing remaining. */
    val remainingRials: Long,
    /** Share of the original amount already repaid, 0..100. */
    val paidPercent: Int,
    /** Days until the due date, or null for a continuous debt without a deadline. */
    val daysLeft: Long?,
) {
    val isSettled: Boolean get() = remainingRials <= 0L
    val isOverdue: Boolean get() = !isSettled && daysLeft != null && daysLeft < 0L
    val isDueToday: Boolean get() = !isSettled && daysLeft == 0L

    val progressFraction: Float
        get() {
            val total = debt.totalAmountRials
            return if (total <= 0L) {
                0f
            } else {
                (debt.paidAmountRials.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
            }
        }
}

/** Combined numbers for every debt, used by the dashboard card and the debt screen header. */
data class DebtSummary(
    val debtCount: Int = 0,
    val activeCount: Int = 0,
    val totalRials: Long = 0L,
    val paidRials: Long = 0L,
    val remainingRials: Long = 0L,
    val overdueCount: Int = 0,
) {
    val hasDebts: Boolean get() = debtCount > 0
    val progressFraction: Float
        get() = if (totalRials <= 0L) {
            0f
        } else {
            (paidRials.toDouble() / totalRials.toDouble()).toFloat().coerceIn(0f, 1f)
        }
    val paidPercent: Int
        get() = if (totalRials <= 0L) {
            0
        } else {
            ((paidRials.toDouble() / totalRials.toDouble()) * 100.0).roundToInt()
        }
}

/**
 * Pure debt math.
 *
 * A debt's remaining balance is always `total - paid`, clamped at zero. Debts are either
 * due-dated (a due date drives `daysLeft`, overdue and "due today") or continuous (no due date,
 * never overdue). A settled debt is never overdue even when its old due date has passed.
 */
object DebtCalculator {

    fun status(debt: Debt, today: JalaliDate = JalaliDate.today()): DebtStatus {
        val total = debt.totalAmountRials.coerceAtLeast(0L)
        val paid = debt.paidAmountRials.coerceIn(0L, total)
        val remaining = total - paid
        val daysLeft = if (debt.isContinuous || debt.dueTimestamp == null) {
            null
        } else {
            ChronoUnit.DAYS.between(
                today.toLocalDate(),
                JalaliDate.fromEpochMillis(debt.dueTimestamp).toLocalDate(),
            )
        }
        return DebtStatus(
            debt = debt,
            remainingRials = remaining,
            paidPercent = if (total <= 0L) 0 else ((paid.toDouble() / total.toDouble()) * 100.0).roundToInt(),
            daysLeft = daysLeft,
        )
    }

    fun statuses(debts: List<Debt>, today: JalaliDate = JalaliDate.today()): List<DebtStatus> =
        debts.map { status(it, today) }

    fun summarize(debts: List<Debt>, today: JalaliDate = JalaliDate.today()): DebtSummary {
        var active = 0
        var total = 0L
        var paidTotal = 0L
        var remainingTotal = 0L
        var overdue = 0
        debts.forEach { debt ->
            val status = status(debt, today)
            val debtTotal = debt.totalAmountRials.coerceAtLeast(0L)
            total += debtTotal
            paidTotal += debt.paidAmountRials.coerceIn(0L, debtTotal)
            remainingTotal += status.remainingRials
            if (!status.isSettled) {
                active++
                if (status.isOverdue) overdue++
            }
        }
        return DebtSummary(
            debtCount = debts.size,
            activeCount = active,
            totalRials = total,
            paidRials = paidTotal,
            remainingRials = remainingTotal,
            overdueCount = overdue,
        )
    }
}
