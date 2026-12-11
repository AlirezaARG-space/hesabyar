package ir.hesabyar.app.presentation.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AccountBudgetCalculator
import ir.hesabyar.app.domain.analytics.AccountBudgetSummary
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.MutableSharedFlow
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
    val monthLabel: String = "",
    val rows: List<BudgetAccountRow> = emptyList(),
    val summary: AccountBudgetSummary = AccountBudgetSummary(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * Whole-account monthly budgets. A limit is stored once per account and reused every month;
 * spending is the sum of all `EXPENSE` rows on that account for the current Jalali month,
 * regardless of category. The optional tag is a free-form badge («حساب پس‌انداز», …).
 */
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val month = JalaliDate.today()

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<BudgetsUiState> = combine(
        accountRepository.observeAccounts(),
        transactionRepository.observeAll(),
        preferencesRepository.amountUnit,
    ) { accounts, transactions, amountUnit ->
        val monthTransactions = transactions.filter {
            it.timestamp in JalaliCalendar.monthRange(month)
        }
        val spent = AccountBudgetCalculator.spentByAccount(transactions, month)
        val summary = AccountBudgetCalculator.summarize(accounts, monthTransactions, month)
        BudgetsUiState(
            isLoading = false,
            monthLabel = month.formatMonthYear(),
            rows = accounts.asSequence()
                .filter { it.isActive }
                .map { account ->
                    BudgetAccountRow(
                        accountId = account.id,
                        bankName = account.bankName,
                        lastFour = account.lastFourDigits,
                        colorHex = account.colorHex,
                        tag = account.budgetTag,
                        budgetRials = account.monthlyBudgetRials?.takeIf { it > 0L },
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

    /** Null or zero clears the limit; the tag can be saved independently. */
    fun saveBudget(accountId: Long, budgetRials: Long?, tag: String?) {
        viewModelScope.launch {
            accountRepository.setMonthlyBudget(
                accountId = accountId,
                budgetRials = budgetRials?.takeIf { it > 0L },
            )
            accountRepository.setBudgetTag(accountId = accountId, tag = tag)
            eventsFlow.emit(
                if (budgetRials == null || budgetRials <= 0L) {
                    "بودجه حذف شد."
                } else {
                    "بودجه ذخیره شد."
                },
            )
        }
    }
}
