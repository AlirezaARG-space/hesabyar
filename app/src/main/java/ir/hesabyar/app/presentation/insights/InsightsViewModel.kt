package ir.hesabyar.app.presentation.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyCalculator
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyInsight
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One expense category and the bucket it is mapped to. */
data class CategoryBucketRow(
    val categoryId: Long,
    val name: String,
    val iconName: String,
    val bucket: SpendingBucket?,
    /** Spending on this category inside the selected month; context for the mapping. */
    val spentRials: Long,
)

data class InsightsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: JalaliDate = JalaliDate.today().startOfMonth(),
    val monthLabel: String = "",
    val canGoNextMonth: Boolean = false,
    val insight: FiftyThirtyTwentyInsight = FiftyThirtyTwentyCalculator.summarize(
        monthTransactions = emptyList(),
        categoryBuckets = emptyMap(),
    ),
    val categoryRows: List<CategoryBucketRow> = emptyList(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * 50/30/20 insight for one Jalali month.
 *
 * Income is the month's `INCOME` total and expenses come from the month's `EXPENSE` rows;
 * internal transfers never appear on either side. The category→bucket mapping is stored on
 * the category itself, so changing a mapping immediately re-splits the month without touching
 * any transaction. Uncategorized rows are surfaced separately rather than guessed.
 */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(JalaliDate.today().startOfMonth())

    val uiState: StateFlow<InsightsUiState> = combine(
        transactionRepository.observeAll(),
        categoryRepository.observeAll(),
        selectedMonth,
        preferencesRepository.amountUnit,
    ) { transactions, categories, month, amountUnit ->
        val range = JalaliCalendar.monthRange(month)
        val monthTransactions = transactions.filter { it.timestamp in range }
        val expenseCategories = categories.filter { it.type == TransactionType.EXPENSE }
        val categoryBuckets = expenseCategories
            .mapNotNull { category ->
                category.spendingBucket?.let { bucket -> category.id to bucket }
            }
            .toMap()
        val spentPerCategory = monthTransactions
            .filter { it.type == TransactionType.EXPENSE && it.categoryId != null }
            .groupBy { it.categoryId!! }
            .mapValues { (_, rows) -> rows.sumOf { it.amountRials } }
        val today = JalaliDate.today()

        InsightsUiState(
            isLoading = false,
            selectedMonth = month,
            monthLabel = month.formatMonthYear(),
            canGoNextMonth = month.startOfMonth() < today.startOfMonth(),
            insight = FiftyThirtyTwentyCalculator.summarize(
                monthTransactions = monthTransactions,
                categoryBuckets = categoryBuckets,
            ),
            categoryRows = expenseCategories
                .map { category ->
                    CategoryBucketRow(
                        categoryId = category.id,
                        name = category.name,
                        iconName = category.iconName,
                        bucket = category.spendingBucket,
                        spentRials = spentPerCategory[category.id] ?: 0L,
                    )
                }
                .sortedWith(
                    compareByDescending<CategoryBucketRow> { it.bucket == null }
                        .thenByDescending { it.spentRials }
                        .thenBy { it.name },
                ),
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )

    fun previousMonth() {
        selectedMonth.value = AnalyticsCalculator.shiftMonth(selectedMonth.value, -1)
    }

    fun nextMonth() {
        val next = AnalyticsCalculator.shiftMonth(selectedMonth.value, 1)
        if (next.startOfMonth() <= JalaliDate.today().startOfMonth()) {
            selectedMonth.value = next
        }
    }

    /** Null clears the mapping, so the category's spending is reported as unclassified. */
    fun setBucket(categoryId: Long, bucket: SpendingBucket?) {
        viewModelScope.launch {
            categoryRepository.updateSpendingBucket(categoryId, bucket)
        }
    }
}
