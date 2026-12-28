package ir.hesabyar.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.AccountBudgetCalculator
import ir.hesabyar.app.domain.analytics.AccountBudgetSummary
import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.analytics.BucketSplit
import ir.hesabyar.app.domain.analytics.DebtCalculator
import ir.hesabyar.app.domain.analytics.DebtSummary
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyCalculator
import ir.hesabyar.app.domain.analytics.MonthSeries
import ir.hesabyar.app.domain.analytics.SavingsGoalCalculator
import ir.hesabyar.app.domain.analytics.SavingsSummary
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.BucketEntryRepository
import ir.hesabyar.app.domain.repository.DebtRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.SavingsGoalRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val accounts: List<Account> = emptyList(),
    val balanceRials: Long = 0L,
    val balanceCaption: String = "موجودی کل",
    val selectedAccountId: Long? = null,
    val selectedAccountLabel: String? = null,
    val selectedMonth: JalaliDate = JalaliDate.today(),
    val monthLabel: String = "",
    val isCurrentMonth: Boolean = true,
    val canGoNextMonth: Boolean = false,
    val monthlyIncomeRials: Long = 0L,
    val monthlyExpenseRials: Long = 0L,
    /** Manual 50/30/20 amounts for the selected month, next to their suggested share. */
    val bucketSplits: List<BucketSplit> = emptyList(),
    val monthSeries: List<MonthSeries> = emptyList(),
    val budgetSummary: AccountBudgetSummary = AccountBudgetSummary(),
    val savingsSummary: SavingsSummary = SavingsSummary(),
    val debtSummary: DebtSummary = DebtSummary(),
    val recentTransactions: List<Transaction> = emptyList(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val privacyMode: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val userName: String = "",
) {
    val hasExpenses: Boolean get() = monthlyExpenseRials > 0L
    val activeAccountCount: Int get() = accounts.count { it.isActive }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    budgetRepository: AccountBudgetRepository,
    savingsGoalRepository: SavingsGoalRepository,
    debtRepository: DebtRepository,
    bucketEntryRepository: BucketEntryRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(JalaliDate.today())
    private val selectedAccountId = MutableStateFlow<Long?>(null)

    private data class MonthWindow(
        val month: JalaliDate,
        val accountId: Long?,
        val savingsGoals: List<SavingsGoal>,
        val bucketEntries: List<BucketEntry>,
        val debts: List<Debt>,
    )

    private val monthWindow = combine(
        selectedMonth,
        selectedAccountId,
        savingsGoalRepository.observeAll(),
        selectedMonth.flatMapLatest { month ->
            bucketEntryRepository.observeForMonth(month.year, month.month)
        },
        debtRepository.observeAll(),
    ) { month, id, goals, entries, debts ->
        MonthWindow(month, id, goals, entries, debts)
    }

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
        budgetRepository.observeAll(),
        monthWindow,
        displayPrefs,
    ) { accounts, allTransactions, budgets, window, prefs ->
        val range = JalaliCalendar.monthRange(window.month)
        val today = JalaliDate.today()
        val isCurrentMonth = window.month.startOfMonth() == today.startOfMonth()
        // A chosen card narrows the balance, the figures, the charts and the recent rows;
        // transfers must match on both sides so money moved between the user's cards counts.
        val selectedAccount = window.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
        val scopedTransactions = selectedAccount?.let { account ->
            allTransactions.filter { it.accountId == account.id || it.targetAccountId == account.id }
        } ?: allTransactions
        val monthTransactions = scopedTransactions.filter { it.timestamp in range }
        val allMonthTransactions = allTransactions.filter { it.timestamp in range }
        val balanceRials = when {
            selectedAccount != null && isCurrentMonth -> selectedAccount.balanceRials
            selectedAccount != null ->
                AnalyticsCalculator.accountBalanceAt(selectedAccount, allTransactions, range.last) ?: 0L
            !isCurrentMonth ->
                // Past months show the balance at the end of that month, not today's total.
                AnalyticsCalculator.endOfMonthBalance(accounts, allTransactions, window.month)
            else -> accounts.filter { it.isActive }.sumOf { it.balanceRials }
        }
        val monthLabel = window.month.formatMonthYear()
        val cardLabel = selectedAccount?.cardLabel()
        DashboardUiState(
            isLoading = false,
            accounts = accounts,
            balanceRials = balanceRials,
            balanceCaption = when {
                cardLabel == null && isCurrentMonth -> "موجودی کل"
                cardLabel == null -> "موجودی پایان $monthLabel"
                isCurrentMonth -> "موجودی «$cardLabel»"
                else -> "موجودی «$cardLabel» پایان $monthLabel"
            },
            selectedAccountId = selectedAccount?.id,
            selectedAccountLabel = cardLabel,
            selectedMonth = window.month,
            monthLabel = monthLabel,
            isCurrentMonth = isCurrentMonth,
            canGoNextMonth = window.month.startOfMonth() < today.startOfMonth(),
            monthlyIncomeRials = monthTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountRials },
            monthlyExpenseRials = monthTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRials },
            bucketSplits = FiftyThirtyTwentyCalculator.summarize(
                monthTransactions = monthTransactions,
                recordedByBucket = window.bucketEntries
                    .groupBy { it.bucket }
                    .mapValues { (_, rows) -> rows.sumOf { it.amountRials } },
            ).splits,
            monthSeries = AnalyticsCalculator.monthlySeries(scopedTransactions, window.month),
            budgetSummary = AccountBudgetCalculator.summarize(
                accounts = selectedAccount?.let { listOf(it) } ?: accounts,
                budgets = budgets,
                transactions = allMonthTransactions,
                month = window.month,
            ),
            savingsSummary = SavingsGoalCalculator.summarize(window.savingsGoals),
            debtSummary = DebtCalculator.summarize(window.debts, today),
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

    fun jumpToDate(date: JalaliDate) {
        val target = date.startOfMonth()
        val maxMonth = JalaliDate.today().startOfMonth()
        selectedMonth.value = if (target <= maxMonth) target else maxMonth
    }

    fun togglePrivacyMode() {
        preferencesRepository.setPrivacyMode(!preferencesRepository.privacyMode.value)
    }

    /** Null selects every card again. */
    fun selectAccount(value: Long?) {
        selectedAccountId.value = value
    }

    fun cycleThemeMode() {
        preferencesRepository.setThemeMode(preferencesRepository.themeMode.value.next())
    }
}
