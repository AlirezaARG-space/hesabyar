package ir.hesabyar.app.domain.credit

/** Inputs for a "spend before the next salary/income arrives" overdraft scenario. */
data class OverdraftSimulationInput(
    val startingBalanceRials: Long,
    val overdraftLimitRials: Long,
    val annualRateBps: Int,
    val incomeRials: Long,
    val spendingBeforeIncomeRials: Long,
    val daysUntilIncome: Int,
)

/** Summary of the simulated days; nothing is persisted or applied to the ledger. */
data class OverdraftSimulationResult(
    val lowestBalanceRials: Long,
    val maxOverdraftRials: Long,
    val overdraftInterestRials: Long,
    val finalBalanceRials: Long,
    val exceedsLimit: Boolean,
    val daysInOverdraft: Int,
    val incomeCoversDebt: Boolean,
)

/**
 * Pure day-by-day simulation of a جاری account overdraft.
 *
 * Spending before the next income is spread over [daysUntilIncome] days; whenever the balance is
 * negative, daily overdraft profit is added to the debt and the lowest balance is tracked. On the
 * last day the incoming salary/income is credited. The simulation only reports what would happen
 * (whether the balance exceeds the ceiling, how much interest accrues and whether the next income
 * clears the debt) — it never changes any account or transaction.
 */
object OverdraftSimulator {

    const val MAX_DAYS = 90

    fun simulate(input: OverdraftSimulationInput): OverdraftSimulationResult {
        val days = input.daysUntilIncome.coerceIn(1, MAX_DAYS)
        val totalSpending = input.spendingBeforeIncomeRials.coerceAtLeast(0L)
        val limit = input.overdraftLimitRials.coerceAtLeast(0L)
        val dailyBase = totalSpending / days
        val extraDays = (totalSpending % days).toInt()

        var balance = input.startingBalanceRials
        var lowest = balance
        var interestTotal = 0L
        var daysInOverdraft = 0
        var exceeds = false

        for (day in 1..days) {
            val todaySpending = dailyBase + if (day <= extraDays) 1L else 0L
            balance -= todaySpending
            if (balance < 0L) {
                daysInOverdraft += 1
                val interest = OverdraftPolicy.dailyInterestRials(-balance, input.annualRateBps)
                if (interest > 0L) {
                    balance -= interest
                    interestTotal += interest
                }
                if (-balance > limit) exceeds = true
            }
            if (balance < lowest) lowest = balance
        }
        balance += input.incomeRials.coerceAtLeast(0L)

        return OverdraftSimulationResult(
            lowestBalanceRials = lowest,
            maxOverdraftRials = OverdraftPolicy.overdraftDebtRials(lowest),
            overdraftInterestRials = interestTotal,
            finalBalanceRials = balance,
            exceedsLimit = exceeds,
            daysInOverdraft = daysInOverdraft,
            incomeCoversDebt = balance >= 0L,
        )
    }
}
