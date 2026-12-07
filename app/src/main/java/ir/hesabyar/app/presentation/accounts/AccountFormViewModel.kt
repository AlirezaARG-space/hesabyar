package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountFormUiState(
    val isLoading: Boolean = false,
    val isEditing: Boolean = false,
    val cardNumber: String = "",
    val bankName: String? = null,
    val colorHex: String = "#00695C",
    val iban: String = "",
    val accountNumber: String = "",
    val balanceInput: String = "",
    val smsSenderId: String = "",
    val isActive: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
)

@HiltViewModel
class AccountFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accountRepository: AccountRepository,
    private val saveAccount: SaveAccountUseCase,
) : ViewModel() {

    private val accountId: Long = savedStateHandle["accountId"] ?: -1L
    private var loadedAccount: Account? = null

    private val _uiState = MutableStateFlow(
        AccountFormUiState(isEditing = accountId > 0L, isLoading = accountId > 0L),
    )
    val uiState = _uiState.asStateFlow()

    init {
        if (accountId > 0L) {
            loadAccount()
        }
    }

    private fun loadAccount() {
        viewModelScope.launch {
            val account = accountRepository.getAccount(accountId)
            if (account == null) {
                _uiState.update {
                    it.copy(isLoading = false, error = "حساب مورد نظر پیدا نشد.")
                }
                return@launch
            }
            loadedAccount = account
            _uiState.value = AccountFormUiState(
                isLoading = false,
                isEditing = true,
                cardNumber = account.cardNumber,
                bankName = account.bankName,
                colorHex = account.colorHex,
                iban = account.iban.orEmpty(),
                accountNumber = account.accountNumber.orEmpty(),
                balanceInput = (account.balanceRials / 10).toString(),
                smsSenderId = account.smsSenderId.orEmpty(),
                isActive = account.isActive,
            )
        }
    }

    fun onCardNumberChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(16)
        _uiState.update { it.copy(cardNumber = digits, error = null) }
    }

    fun onIbanChange(value: String) {
        val normalized = PersianDigits.normalize(value)
            .filter { it.isLetterOrDigit() }
            .uppercase()
            .take(26)
        _uiState.update { it.copy(iban = normalized, error = null) }
    }

    fun onAccountNumberChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(30)
        _uiState.update { it.copy(accountNumber = digits) }
    }

    fun onBalanceChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(balanceInput = digits, error = null) }
    }

    fun onSmsSenderChange(value: String) {
        _uiState.update { it.copy(smsSenderId = value.take(40)) }
    }

    fun onActiveChange(value: Boolean) {
        _uiState.update { it.copy(isActive = value) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                saveAccount(
                    Account(
                        id = if (state.isEditing) accountId else 0L,
                        bankName = state.bankName.orEmpty(),
                        cardNumber = state.cardNumber,
                        accountNumber = state.accountNumber.ifBlank { null },
                        iban = state.iban.ifBlank { null },
                        balanceRials = MoneyFormatter.parseToRials(state.balanceInput) ?: 0L,
                        smsSenderId = state.smsSenderId.ifBlank { null },
                        colorHex = state.colorHex,
                        isActive = state.isActive,
                    ),
                )
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ذخیره حساب ناموفق بود.",
                    )
                }
            }
        }
    }

    fun delete() {
        val account = loadedAccount ?: return
        viewModelScope.launch {
            try {
                accountRepository.deleteAccount(account)
                _uiState.update { it.copy(deleted = true) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(error = throwable.message ?: "حذف حساب ناموفق بود.")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
