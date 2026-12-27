package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class TransactionFilter(val label: String) {
    ALL("همه"),
    INCOME("درآمد"),
    EXPENSE("هزینه"),
}

/** How wide a time window the transactions list covers. */
enum class TransactionScope(val label: String) {
    MONTH("ماه"),
    YEAR("سال"),
    ALL("همه"),
}

data class TransactionSection(
    val title: String,
    val transactions: List<Transaction>,
)

data class TransactionsUiState(
    val filter: TransactionFilter = TransactionFilter.ALL,
    val scope: TransactionScope = TransactionScope.MONTH,
    val sections: List<TransactionSection> = emptyList(),
    val incomeRials: Long = 0L,
    val expenseRials: Long = 0L,
    val totalCount: Int = 0,
    val isLoading: Boolean = true,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val selectedMonth: JalaliDate = JalaliDate.today(),
    /** Header text for the selected month/year/scope. */
    val periodLabel: String = "",
    val canGoNext: Boolean = false,
    /** Null means «همه کارتها». */
    val accounts: List<Account> = emptyList(),
    val selectedAccountId: Long? = null,
    val selectedAccountLabel: String? = null,
    val balanceRials: Long = 0L,
    val balanceCaption: String = "موجودی کل",
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    accountRepository: AccountRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(TransactionFilter.ALL)
    private val selectedMonth = MutableStateFlow(JalaliDate.today())
    private val scope = MutableStateFlow(TransactionScope.MONTH)
    private val selectedAccountId = MutableStateFlow<Long?>(null)

    private data class Window(
        val scope: TransactionScope,
        val month: JalaliDate,
        val accountId: Long?,
    )

    private val window = combine(
        scope,
        selectedMonth,
        selectedAccountId,
    ) { scope, month, id ->
        Window(scope, month, id)
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeAll().distinctUntilChanged(),
        accountRepository.observeAccounts().distinctUntilChanged(),
        filter,
        window,
        preferencesRepository.amountUnit,
    ) { transactions, accounts, selectedFilter, current, amountUnit ->
        val range = current.range()
        val scoped = if (range == null) {
            transactions
        } else {
            transactions.filter { it.timestamp in range }
        }
        val cardScoped = current.accountId?.let { id ->
            scoped.filter { it.accountId == id || it.targetAccountId == id }
        } ?: scoped
        val filtered = when (selectedFilter) {
            TransactionFilter.ALL -> cardScoped
            TransactionFilter.INCOME ->
                cardScoped.filter { it.type == TransactionType.INCOME }
            TransactionFilter.EXPENSE ->
                cardScoped.filter { it.type == TransactionType.EXPENSE }
        }

        val today = JalaliDate.today()
        val yesterday = today.plusDays(-1)
        val sections = filtered
            .groupBy { dayLabel(it.timestamp, today, yesterday) }
            .map { (title, rows) -> TransactionSection(title, rows) }

        val selectedAccount = current.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
        TransactionsUiState(
            filter = selectedFilter,
            scope = current.scope,
            sections = sections,
            incomeRials = cardScoped
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountRials },
            expenseRials = cardScoped
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRials },
            totalCount = filtered.size,
            isLoading = false,
            amountUnit = amountUnit,
            selectedMonth = current.month,
            periodLabel = current.periodLabel(),
            canGoNext = current.canGoNext(today),
            accounts = accounts,
            selectedAccountId = current.accountId,
            selectedAccountLabel = selectedAccount?.cardLabel(),
            balanceRials = current.balance(accounts, transactions, range),
            balanceCaption = current.balanceCaption(selectedAccount?.cardLabel()),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState(periodLabel = JalaliDate.today().formatMonthYear()),
    )

    fun setFilter(value: TransactionFilter) {
        filter.value = value
    }

    fun setScope(value: TransactionScope) {
        scope.value = value
    }

    /** Null selects every card again. */
    fun setAccount(value: Long?) {
        selectedAccountId.value = value
    }

    fun previousPeriod() {
        selectedMonth.value = when (scope.value) {
            TransactionScope.MONTH -> AnalyticsCalculator.shiftMonth(selectedMonth.value, -1)
            TransactionScope.YEAR -> AnalyticsCalculator.shiftMonth(selectedMonth.value, -12)
            TransactionScope.ALL -> selectedMonth.value
        }
    }

    fun nextPeriod() {
        val today = JalaliDate.today()
        val next = when (scope.value) {
            TransactionScope.MONTH -> AnalyticsCalculator.shiftMonth(selectedMonth.value, 1)
            TransactionScope.YEAR -> AnalyticsCalculator.shiftMonth(selectedMonth.value, 12)
            TransactionScope.ALL -> selectedMonth.value
        }
        if (next.startOfMonth() <= today.startOfMonth()) {
            selectedMonth.value = next
        }
    }

    private fun Window.range(): LongRange? = when (scope) {
        TransactionScope.MONTH -> JalaliCalendar.monthRange(month)
        TransactionScope.YEAR -> JalaliDate(month.year, 1, 1).startOfDayMillis()..
            JalaliDate(month.year, 12, JalaliCalendar.daysInMonth(month.year, 12)).endOfDayMillis()
        TransactionScope.ALL -> null
    }

    private fun Window.periodLabel(): String = when (scope) {
        TransactionScope.MONTH -> month.formatMonthYear()
        TransactionScope.YEAR -> "سال ${PersianDigits.toPersian(month.year)}"
        TransactionScope.ALL -> "همه تراکنش‌ها"
    }

    private fun Window.canGoNext(today: JalaliDate): Boolean = when (scope) {
        TransactionScope.MONTH -> month.startOfMonth() < today.startOfMonth()
        TransactionScope.YEAR -> month.year < today.year
        TransactionScope.ALL -> false
    }

    private fun Window.balance(
        accounts: List<Account>,
        transactions: List<Transaction>,
        range: LongRange?,
    ): Long {
        val account = accountId?.let { id -> accounts.firstOrNull { it.id == id } }
        if (account != null) {
            return if (range == null) {
                account.balanceRials
            } else {
                AnalyticsCalculator.accountBalanceAt(account, transactions, range.last) ?: 0L
            }
        }
        return if (range == null) {
            accounts.filter { it.isActive }.sumOf { it.balanceRials }
        } else {
            AnalyticsCalculator.balanceAt(accounts, transactions, range.last)
        }
    }

    private fun Window.balanceCaption(accountLabel: String?): String = when (scope) {
        TransactionScope.ALL -> if (accountLabel != null) "موجودی «$accountLabel»" else "موجودی کل فعلی"
        TransactionScope.MONTH -> if (accountLabel != null) {
            "موجودی «$accountLabel» پایان ${month.formatMonthYear()}"
        } else {
            "موجودی کل پایان ${month.formatMonthYear()}"
        }
        TransactionScope.YEAR -> if (accountLabel != null) {
            "موجودی «$accountLabel» پایان سال ${PersianDigits.toPersian(month.year)}"
        } else {
            "موجودی کل پایان سال ${PersianDigits.toPersian(month.year)}"
        }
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
