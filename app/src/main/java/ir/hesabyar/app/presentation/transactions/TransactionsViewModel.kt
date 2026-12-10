package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class TransactionFilter(val label: String) {
    ALL("همه"),
    INCOME("درآمد"),
    EXPENSE("هزینه"),
}

data class TransactionSection(
    val title: String,
    val transactions: List<Transaction>,
)

data class TransactionsUiState(
    val filter: TransactionFilter = TransactionFilter.ALL,
    val sections: List<TransactionSection> = emptyList(),
    val incomeRials: Long = 0L,
    val expenseRials: Long = 0L,
    val totalCount: Int = 0,
    val isLoading: Boolean = true,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val selectedMonth: JalaliDate = JalaliDate.today(),
    val monthLabel: String = "",
    val canGoNextMonth: Boolean = false,
    /** True while the list shows every month instead of the selected one. */
    val showAllMonths: Boolean = false,
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(TransactionFilter.ALL)
    private val selectedMonth = MutableStateFlow(JalaliDate.today())
    private val showAllMonths = MutableStateFlow(false)

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeAll(),
        filter,
        selectedMonth,
        showAllMonths,
        preferencesRepository.amountUnit,
    ) { transactions, selectedFilter, month, allMonths, amountUnit ->
        val scoped = if (allMonths) {
            transactions
        } else {
            val range = JalaliCalendar.monthRange(month)
            transactions.filter { it.timestamp in range }
        }
        val filtered = when (selectedFilter) {
            TransactionFilter.ALL -> scoped
            TransactionFilter.INCOME ->
                scoped.filter { it.type == TransactionType.INCOME }
            TransactionFilter.EXPENSE ->
                scoped.filter { it.type == TransactionType.EXPENSE }
        }
        val today = JalaliDate.today()
        val yesterday = today.plusDays(-1)
        val sections = filtered
            .groupBy { dayLabel(it.timestamp, today, yesterday) }
            .map { (title, rows) -> TransactionSection(title, rows) }

        TransactionsUiState(
            filter = selectedFilter,
            sections = sections,
            incomeRials = scoped
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountRials },
            expenseRials = scoped
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRials },
            totalCount = filtered.size,
            isLoading = false,
            amountUnit = amountUnit,
            selectedMonth = month,
            monthLabel = if (allMonths) "همه ماه‌ها" else month.formatMonthYear(),
            canGoNextMonth = !allMonths && month.startOfMonth() < today.startOfMonth(),
            showAllMonths = allMonths,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState(monthLabel = JalaliDate.today().formatMonthYear()),
    )

    fun setFilter(value: TransactionFilter) {
        filter.value = value
    }

    fun previousMonth() {
        selectedMonth.value = AnalyticsCalculator.shiftMonth(selectedMonth.value, -1)
    }

    fun nextMonth() {
        val next = AnalyticsCalculator.shiftMonth(selectedMonth.value, 1)
        if (next.startOfMonth() <= JalaliDate.today().startOfMonth()) {
            selectedMonth.value = next
        }
    }

    /** Switches between one Jalali month and every transaction ever recorded. */
    fun toggleAllMonths() {
        showAllMonths.value = !showAllMonths.value
    }

    private fun dayLabel(timestamp: Long, today: JalaliDate, yesterday: JalaliDate): String {
        val date = JalaliDate.fromEpochMillis(timestamp)
        return when {
            date == today -> "امروز"
            date == yesterday -> "دیروز"
            date.year == today.year -> date.formatWeekdayDayMonth()
            else -> "${date.formatWeekdayDayMonth()} ${PersianDigits.toPersian(date.year)}"
        }
    }
}
