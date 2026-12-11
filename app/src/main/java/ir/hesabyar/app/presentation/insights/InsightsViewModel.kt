package ir.hesabyar.app.presentation.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyCalculator
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyInsight
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.repository.BucketEntryRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InsightsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: JalaliDate = JalaliDate.today().startOfMonth(),
    val monthLabel: String = "",
    val canGoNextMonth: Boolean = false,
    val insight: FiftyThirtyTwentyInsight = FiftyThirtyTwentyCalculator.summarize(
        monthTransactions = emptyList(),
        recordedByBucket = emptyMap(),
    ),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * 50/30/20 insight for one Jalali month.
 *
 * The screen suggests 50/30/20 of the month's income. The recorded amounts are manual entries the
 * user adds through the month with the plus button on each bucket; categories and transactions are
 * not mapped to buckets. Internal transfers are not income, so they never affect the suggestion.
 */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    private val bucketEntryRepository: BucketEntryRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(JalaliDate.today().startOfMonth())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val entriesForMonth = selectedMonth.flatMapLatest { month ->
        bucketEntryRepository.observeForMonth(month.year, month.month)
    }

    val uiState: StateFlow<InsightsUiState> = combine(
        transactionRepository.observeAll(),
        entriesForMonth,
        selectedMonth,
        preferencesRepository.amountUnit,
    ) { transactions, entries, month, amountUnit ->
        val range = JalaliCalendar.monthRange(month)
        val monthTransactions = transactions.filter { it.timestamp in range }
        val recordedByBucket = entries
            .groupBy { it.bucket }
            .mapValues { (_, rows) -> rows.sumOf { it.amountRials } }
        val today = JalaliDate.today()

        InsightsUiState(
            isLoading = false,
            selectedMonth = month,
            monthLabel = month.formatMonthYear(),
            canGoNextMonth = month.startOfMonth() < today.startOfMonth(),
            insight = FiftyThirtyTwentyCalculator.summarize(
                monthTransactions = monthTransactions,
                recordedByBucket = recordedByBucket,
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

    /** Adds a manual amount to [bucket] for the selected month. Non-positive values are ignored. */
    fun addToBucket(bucket: SpendingBucket, amountRials: Long) {
        if (amountRials <= 0L) return
        val month = selectedMonth.value
        viewModelScope.launch {
            bucketEntryRepository.add(month.year, month.month, bucket, amountRials)
        }
    }
}
