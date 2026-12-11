package ir.hesabyar.app.presentation.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AccountBudgetCalculator
import ir.hesabyar.app.domain.analytics.AccountBudgetSummary
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/** One account row on the budget page; every active account appears, budget or not. */
data class BudgetAccountRow(
    val accountId: Long,
    val bankName: String,
    val lastFour: String,
    val colorHex: String,
    val tag: String?,
    val budgetRials: Long?,
    val spentRials: Long,
) {
    val hasBudget: Boolean get() = (budgetRials ?: 0L) > 0L
    val remainingRials: Long get() = (budgetRials ?: 0L) - spentRials
    val isOverBudget: Boolean get() = hasBudget && spentRials > (budgetRials ?: 0L)
    val usedPercent: Int
        get() {
            val budget = budgetRials ?: 0L
            return if (budget <= 0L) {
                0
            } else {
                ((spentRials.toDouble() / budget.toDouble()) * 100.0).roundToInt()
            }
        }
}

data class BudgetsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: JalaliDate = JalaliDate.today().startOfMonth(),
    val selectedMonthLabel: String = "",
    val currentMonthLabel: String = "",
    val nextMonthLabel: String = "",
    val isNextMonth: Boolean = false,
    val hasNextMonthBudget: Boolean = false,
    val rows: List<BudgetAccountRow> = emptyList(),
    val summary: AccountBudgetSummary = AccountBudgetSummary(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * Per-account monthly budgets with a two-month view: the running month and the next one.
 *
 * A limit is stored per account *and* per month (see [AccountBudget]), so planning next month
 * never overwrites this month's ceiling. Spending is the sum of all `EXPENSE` rows on the
 * account inside the selected Jalali month, regardless of category. The optional tag is a
 * free-form badge on the account («حساب پس‌انداز», …) and is shared by both months.
 */
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val budgetRepository: AccountBudgetRepository,
    transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val currentMonth = JalaliDate.today().startOfMonth()
    private val nextMonth = AnalyticsCalculator.shiftMonth(currentMonth, 1).startOfMonth()

    /** 0 = this month, 1 = next month. */
    private val selectedOffset = MutableStateFlow(0)

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<BudgetsUiState> = combine(
        accountRepository.observeAccounts(),
        transactionRepository.observeAll(),
        budgetRepository.observeAll(),
        preferencesRepository.amountUnit,
        selectedOffset,
    ) { accounts, transactions, budgets, amountUnit, offset ->
        val month = monthFor(offset)
        val spent = AccountBudgetCalculator.spentByAccount(transactions, month)
        val limits = budgets.asSequence()
            .filter { it.isFor(month) }
            .associate { it.accountId to it.budgetRials }
        val summary = AccountBudgetCalculator.summarize(
            accounts = accounts,
            budgets = budgets,
            transactions = transactions,
            month = month,
        )
        BudgetsUiState(
            isLoading = false,
            selectedMonth = month,
            selectedMonthLabel = month.formatMonthYear(),
            currentMonthLabel = currentMonth.formatMonthYear(),
            nextMonthLabel = nextMonth.formatMonthYear(),
            isNextMonth = offset == 1,
            hasNextMonthBudget = budgets.any { it.isFor(nextMonth) },
            rows = accounts.asSequence()
                .filter { it.isActive }
                .map { account ->
                    BudgetAccountRow(
                        accountId = account.id,
                        bankName = account.bankName,
                        lastFour = account.lastFourDigits,
                        colorHex = account.colorHex,
                        tag = account.budgetTag,
                        budgetRials = limits[account.id]?.takeIf { it > 0L },
                        spentRials = spent[account.id] ?: 0L,
                    )
                }
                .sortedWith(
                    compareByDescending<BudgetAccountRow> { it.hasBudget }
                        .thenByDescending { it.usedPercent }
                        .thenBy { it.bankName },
                )
                .toList(),
            summary = summary,
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetsUiState(),
    )

    /** Use 1 to plan the next month; 0 returns to the running month. */
    fun selectMonth(offset: Int) {
        selectedOffset.value = offset.coerceIn(0, 1)
    }

    /**
     * Null or zero clears the limit for the selected month; the tag is account-level and is
     * saved independently, so it survives clearing the amount.
     */
    fun saveBudget(accountId: Long, budgetRials: Long?, tag: String?) {
        val month = monthFor(selectedOffset.value)
        viewModelScope.launch {
            budgetRepository.setBudget(
                accountId = accountId,
                month = month,
                budgetRials = budgetRials?.takeIf { it > 0L },
            )
            accountRepository.setBudgetTag(accountId = accountId, tag = tag)
            val monthLabel = month.formatMonthYear()
            eventsFlow.emit(
                if (budgetRials == null || budgetRials <= 0L) {
                    "بودجهٔ $monthLabel حذف شد."
                } else {
                    "بودجهٔ $monthLabel ذخیره شد."
                },
            )
        }
    }

    private fun monthFor(offset: Int): JalaliDate =
        if (offset == 1) nextMonth else currentMonth
}
