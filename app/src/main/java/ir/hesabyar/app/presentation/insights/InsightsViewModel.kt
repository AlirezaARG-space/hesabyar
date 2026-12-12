package ir.hesabyar.app.presentation.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

/**
 * 50/30/20 insight for the running Jalali month.
 *
 * The screen starts at this month and never navigates into earlier months: the feature was
 * introduced for amounts the user records from now on. The app suggests 50/30/20 of the month's
 * income; each bucket's actual amount is the sum of its manual entries, added with the plus
 * button and removable individually. Categories and transactions are not mapped to buckets.
 */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    private val bucketEntryRepository: BucketEntryRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val currentMonth = JalaliDate.today().startOfMonth()

    private val entriesForMonth =
        bucketEntryRepository.observeForMonth(currentMonth.year, currentMonth.month)

    val uiState: StateFlow<InsightsUiState> = combine(
        transactionRepository.observeAll(),
        entriesForMonth,
        preferencesRepository.amountUnit,
    ) { transactions, entries, amountUnit ->
        val range = JalaliCalendar.monthRange(currentMonth)
        val monthTransactions = transactions.filter { it.timestamp in range }
        val recordedByBucket = entries
            .groupBy { it.bucket }
            .mapValues { (_, rows) -> rows.sumOf { it.amountRials } }

        InsightsUiState(
            isLoading = false,
            selectedMonth = currentMonth,
            monthLabel = currentMonth.formatMonthYear(),
            insight = FiftyThirtyTwentyCalculator.summarize(
                monthTransactions = monthTransactions,
                recordedByBucket = recordedByBucket,
            ),
            entriesByBucket = entries.groupBy { it.bucket },
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )

    /** Adds a manual amount to [bucket] for this month. Non-positive values are ignored. */
    fun addToBucket(bucket: SpendingBucket, amountRials: Long) {
        if (amountRials <= 0L) return
        viewModelScope.launch {
            bucketEntryRepository.add(
                year = currentMonth.year,
                month = currentMonth.month,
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
}
