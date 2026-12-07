package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.MAX_ACCOUNTS
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AccountsUiState(
    val accounts: List<Account> = emptyList(),
    val canAddAccount: Boolean = true,
    val limit: Int = MAX_ACCOUNTS,
)

@HiltViewModel
class AccountsViewModel @Inject constructor(
    accountRepository: AccountRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountsUiState> = accountRepository.observeAccounts()
        .map { accounts ->
            AccountsUiState(
                accounts = accounts,
                canAddAccount = accounts.size < MAX_ACCOUNTS,
                limit = MAX_ACCOUNTS,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AccountsUiState(),
        )
}
