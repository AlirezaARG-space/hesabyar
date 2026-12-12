package ir.hesabyar.app.presentation.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyCalculator
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyInsight
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.repository.BucketEntryRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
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
    val insight: FiftyThirtyTwentyInsight = FiftyThirtyTwentyCalculator.summarize(
        monthTransactions = emptyList(),
        recordedByBucket = emptyMap(),
    ),
    /** The month's manual entries grouped by bucket, oldest first; used to undo a mistake. */
    val entriesByBucket: Map<SpendingBucket, List<BucketEntry>> = emptyMap(),
    val canGoPreviousMonth: Boolean = false,
    val canGoNextMonth: Boolean = false,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * 50/30/20 insight starting at the month this install first ran.
 *
 * The screen opens on the install month stored in preferences and can move forwards up to the
 * running month; going back stops at the install month. Amounts recorded in a past month stay in
 * that month. Each bucket's actual amount is the sum of its manual entries, added
 * with the plus button and removable individually. Categories and transactions are not mapped to
 * buckets.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    private val bucketEntryRepository: BucketEntryRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val currentMonth = JalaliDate.today().startOfMonth()

    /** The first month the insight may show; falls back to this month when unset. */
    private val startMonth: JalaliDate = parseMonthKey(preferencesRepository.insightStartMonth.value)
        ?: currentMonth.also { preferencesRepository.setInsightStartMonth(monthKey(it)) }

    /** Opens on the install month; the left arrow walks forward from there to the running month. */
    private val selectedMonth = MutableStateFlow(startMonth)

    private val entriesForSelectedMonth = selectedMonth.flatMapLatest { month ->
        bucketEntryRepository.observeForMonth(month.year, month.month)
    }

    val uiState: StateFlow<InsightsUiState> = combine(
        transactionRepository.observeAll(),
        entriesForSelectedMonth,
        selectedMonth,
        preferencesRepository.amountUnit,
    ) { transactions, entries, month, amountUnit ->
        val range = JalaliCalendar.monthRange(month)
        val monthTransactions = transactions.filter { it.timestamp in range }
        val recordedByBucket = entries
            .groupBy { it.bucket }
            .mapValues { (_, rows) -> rows.sumOf { it.amountRials } }

        InsightsUiState(
            isLoading = false,
            selectedMonth = month,
            monthLabel = month.formatMonthYear(),
            insight = FiftyThirtyTwentyCalculator.summarize(
                monthTransactions = monthTransactions,
                recordedByBucket = recordedByBucket,
            ),
            entriesByBucket = entries.groupBy { it.bucket },
            canGoPreviousMonth = month > startMonth,
            canGoNextMonth = month < currentMonth,
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )

    /** Moves one month back, never before the install month. */
    fun previousMonth() {
        val month = selectedMonth.value
        if (month > startMonth) {
            selectedMonth.value = AnalyticsCalculator.shiftMonth(month, -1).startOfMonth()
        }
    }

    /** Moves one month forward, never past the running month. */
    fun nextMonth() {
        val month = selectedMonth.value
        if (month < currentMonth) {
            selectedMonth.value = AnalyticsCalculator.shiftMonth(month, 1).startOfMonth()
        }
    }

    /** Adds a manual amount to [bucket] for the selected month. Non-positive values are ignored. */
    fun addToBucket(bucket: SpendingBucket, amountRials: Long) {
        if (amountRials <= 0L) return
        viewModelScope.launch {
            bucketEntryRepository.add(
                year = selectedMonth.value.year,
                month = selectedMonth.value.month,
                bucket = bucket,
                amountRials = amountRials,
            )
        }
    }

    /** Removes one recorded amount so a wrong entry can be undone. */
    fun removeEntry(entryId: Long) {
        if (entryId <= 0L) return
        viewModelScope.launch { bucketEntryRepository.delete(entryId) }
    }

    private companion object {
        fun monthKey(month: JalaliDate): String = "${month.year}-${month.month}"

        fun parseMonthKey(key: String?): JalaliDate? {
            val parts = key?.split('-') ?: return null
            if (parts.size != 2) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            if (month !in 1..12) return null
            return JalaliDate(year, month, 1)
        }
    }
}
