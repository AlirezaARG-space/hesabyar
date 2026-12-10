package ir.hesabyar.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.analytics.CategorySlice
import ir.hesabyar.app.domain.analytics.MonthSeries
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val accounts: List<Account> = emptyList(),
    val totalBalanceRials: Long = 0L,
    val selectedMonth: JalaliDate = JalaliDate.today(),
    val monthLabel: String = "",
    val isCurrentMonth: Boolean = true,
    val canGoNextMonth: Boolean = false,
    val monthlyIncomeRials: Long = 0L,
    val monthlyExpenseRials: Long = 0L,
    val expenseSlices: List<CategorySlice> = emptyList(),
    val monthSeries: List<MonthSeries> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val privacyMode: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val userName: String = "",
) {
    val hasExpenses: Boolean get() = monthlyExpenseRials > 0L
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(JalaliDate.today())

    private data class DisplayPrefs(
        val amountUnit: AmountUnit,
        val privacyMode: Boolean,
        val userName: String,
        val themeMode: AppThemeMode,
    )

    private val displayPrefs = combine(
        preferencesRepository.amountUnit,
        preferencesRepository.privacyMode,
        preferencesRepository.userName,
        preferencesRepository.themeMode,
    ) { amountUnit, privacyMode, userName, themeMode ->
        DisplayPrefs(amountUnit, privacyMode, userName, themeMode)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        accountRepository.observeAccounts(),
        transactionRepository.observeAll(),
        selectedMonth,
        displayPrefs,
    ) { accounts, allTransactions, month, prefs ->
        val range = JalaliCalendar.monthRange(month)
        val monthTransactions = allTransactions.filter { it.timestamp in range }
        val today = JalaliDate.today()
        val isCurrentMonth = month.startOfMonth() == today.startOfMonth()
        val activeAccounts = accounts.filter { it.isActive }
        DashboardUiState(
            isLoading = false,
            accounts = accounts,
            totalBalanceRials = if (isCurrentMonth) {
                activeAccounts.sumOf { it.balanceRials }
            } else {
                // Past months show the balance at the end of that month, not today's total.
                AnalyticsCalculator.endOfMonthBalance(accounts, allTransactions, month)
            },
            selectedMonth = month,
            monthLabel = month.formatMonthYear(),
            isCurrentMonth = isCurrentMonth,
            canGoNextMonth = month.startOfMonth() < today.startOfMonth(),
            monthlyIncomeRials = monthTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountRials },
            monthlyExpenseRials = monthTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRials },
            expenseSlices = AnalyticsCalculator.expenseBreakdown(monthTransactions),
            monthSeries = AnalyticsCalculator.monthlySeries(allTransactions, month),
            recentTransactions = monthTransactions.take(6),
            amountUnit = prefs.amountUnit,
            privacyMode = prefs.privacyMode,
            themeMode = prefs.themeMode,
            userName = prefs.userName,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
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

    fun togglePrivacyMode() {
        preferencesRepository.setPrivacyMode(!preferencesRepository.privacyMode.value)
    }

    fun cycleThemeMode() {
        preferencesRepository.setThemeMode(preferencesRepository.themeMode.value.next())
    }
}
