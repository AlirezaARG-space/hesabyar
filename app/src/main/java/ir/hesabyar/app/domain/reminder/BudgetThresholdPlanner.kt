package ir.hesabyar.app.domain.reminder

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits

/** Usage thresholds a monthly account budget can cross. */
enum class BudgetThreshold(val percent: Int) {
    EIGHTY(80),
    HUNDRED(100),
}

/** One account that just crossed [threshold] for [month]; [accountLabel] never holds amounts. */
data class BudgetThresholdAlert(
    val accountId: Long,
    val accountLabel: String,
    val threshold: BudgetThreshold,
    val month: JalaliDate,
    val monthKey: String,
)

data class BudgetThresholdEvaluation(
    val alerts: List<BudgetThresholdAlert>,
    /**
     * Every reached threshold key, including lower ones skipped by a single large expense, so the
     * caller can persist them together and never posts 80% after 100% was already reported.
     */
    val reachedKeys: Set<String>,
)

/**
 * Pure rule for the 80% / 100% monthly budget alerts.
 *
 * A budget belongs to one active account and one Jalali month. Spending is the sum of that
 * month's `EXPENSE` rows on the account (the same definition the budget screen uses); income and
 * transfers never count. Each threshold is announced at most once per account and month: the
 * notified keys live in local preferences so an app restart cannot repeat an alert, while a new
 * month starts clean. When one expense jumps straight past 100%, only the 100% alert is produced
 * and both keys are reported as reached.
 */
object BudgetThresholdPlanner {

    const val EIGHTY_PERCENT = 80
    const val FULL_PERCENT = 100

    fun monthKey(month: JalaliDate): String = "${month.year}-${month.month}"

    fun key(month: JalaliDate, accountId: Long, threshold: BudgetThreshold): String =
        "${monthKey(month)}:$accountId:${threshold.percent}"

    /** «بانک ملی ایران ۵۱۲۷» — the same label the budget rows use, never the full card number. */
    fun accountLabel(account: Account): String {
        val four = PersianDigits.toPersian(account.lastFourDigits)
        return listOf(account.bankName.trim(), four)
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    fun evaluate(
        month: JalaliDate,
        accounts: List<Account>,
        budgets: List<AccountBudget>,
        spentByAccount: Map<Long, Long>,
        reachedKeysAlreadyNotified: Set<String>,
    ): BudgetThresholdEvaluation {
        val limits = budgets.asSequence()
            .filter { it.isFor(month) && it.budgetRials > 0L }
            .associate { it.accountId to it.budgetRials }

        val alerts = mutableListOf<BudgetThresholdAlert>()
        val reachedKeys = mutableSetOf<String>()
        accounts.asSequence()
            .filter { it.isActive && it.id in limits }
            .sortedBy { it.id }
            .forEach { account ->
                val budget = limits.getValue(account.id)
                val spent = spentByAccount[account.id] ?: 0L
                val reached = buildList {
                    // Long math: budget and spending are Rials and well inside five orders of
                    // magnitude of the overflow limit; no floating point touches money.
                    if (spent > 0L && spent * 100L >= budget * EIGHTY_PERCENT.toLong()) {
                        add(BudgetThreshold.EIGHTY)
                    }
                    if (spent >= budget) add(BudgetThreshold.HUNDRED)
                }
                if (reached.isEmpty()) return@forEach
                val keys = reached.associateWith { threshold -> key(month, account.id, threshold) }
                reachedKeys += keys.values
                val pending = reached.filter { keys.getValue(it) !in reachedKeysAlreadyNotified }
                if (pending.isNotEmpty()) {
                    alerts += BudgetThresholdAlert(
                        accountId = account.id,
                        accountLabel = accountLabel(account),
                        threshold = pending.last(),
                        month = month,
                        monthKey = monthKey(month),
                    )
                }
            }
        return BudgetThresholdEvaluation(alerts = alerts, reachedKeys = reachedKeys)
    }
}
