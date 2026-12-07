package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.MAX_ACCOUNTS
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AccountsUiState(
    val accounts: List<Account> = emptyList(),
    val canAddAccount: Boolean = true,
    val limit: Int = MAX_ACCOUNTS,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

@HiltViewModel
class AccountsViewModel @Inject constructor(
    accountRepository: AccountRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountsUiState> = combine(
        accountRepository.observeAccounts(),
        preferencesRepository.amountUnit,
    ) { accounts, amountUnit ->
        AccountsUiState(
            accounts = accounts,
            canAddAccount = accounts.size < MAX_ACCOUNTS,
            limit = MAX_ACCOUNTS,
            amountUnit = amountUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountsUiState(),
    )
}
