package ir.hesabyar.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val accounts: List<Account> = emptyList(),
    val totalBalanceRials: Long = 0L,
    val monthLabel: String = "",
    val monthlyIncomeRials: Long = 0L,
    val monthlyExpenseRials: Long = 0L,
    val recentTransactions: List<Transaction> = emptyList(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val month: JalaliDate = JalaliDate.today()
    private val monthRange = JalaliCalendar.monthRange(month)

    val uiState: StateFlow<DashboardUiState> = combine(
        accountRepository.observeAccounts(),
        transactionRepository.observeBetween(monthRange.first, monthRange.last),
        transactionRepository.observeRecent(6),
        preferencesRepository.amountUnit,
    ) { accounts, monthTransactions, recent, amountUnit ->
        DashboardUiState(
            isLoading = false,
            accounts = accounts,
            totalBalanceRials = accounts.filter { it.isActive }.sumOf { it.balanceRials },
            monthLabel = month.formatMonthYear(),
            monthlyIncomeRials = monthTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountRials },
            monthlyExpenseRials = monthTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRials },
            recentTransactions = recent,
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(monthLabel = month.formatMonthYear()),
    )
}
