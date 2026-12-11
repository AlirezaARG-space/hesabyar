package ir.hesabyar.app.presentation.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.BudgetCalculator
import ir.hesabyar.app.domain.analytics.BudgetSummary
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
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

/** An expense category that still has no limit for the shown month. */
data class UnbudgetedCategory(
    val id: Long,
    val name: String,
    val iconName: String?,
    val spentRials: Long,
)

data class BudgetsUiState(
    val isLoading: Boolean = true,
    val monthLabel: String = "",
    val summary: BudgetSummary = BudgetSummary(),
    val unbudgeted: List<UnbudgetedCategory> = emptyList(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * Monthly category budgets. The limit is stored once per category and reused every month;
 * the screen compares it with the current Jalali month's expenses.
 */
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val month = JalaliDate.today()

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<BudgetsUiState> = combine(
        categoryRepository.observeByType(TransactionType.EXPENSE),
        transactionRepository.observeAll(),
        preferencesRepository.amountUnit,
    ) { categories, transactions, amountUnit ->
        val summary = BudgetCalculator.summarize(categories, transactions, month)
        val spent = BudgetCalculator.spentByCategory(transactions, month)
        val budgetedIds = summary.rows.map { it.categoryId }.toSet()
        BudgetsUiState(
            isLoading = false,
            monthLabel = month.formatMonthYear(),
            summary = summary,
            unbudgeted = categories
                .filter { it.id !in budgetedIds }
                .map {
                    UnbudgetedCategory(
                        id = it.id,
                        name = it.name,
                        iconName = it.iconName,
                        spentRials = spent[it.id] ?: 0L,
                    )
                }
                .sortedBy { it.name },
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetsUiState(),
    )

    /** Null or zero clears the limit. */
    fun saveBudget(categoryId: Long, budgetRials: Long?) {
        viewModelScope.launch {
            categoryRepository.setMonthlyBudget(
                categoryId = categoryId,
                budgetRials = budgetRials?.takeIf { it > 0L },
            )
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
