package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.UiMoney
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
    val smsSenderIdsInput: String = "",
    val isActive: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

@HiltViewModel
class AccountFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accountRepository: AccountRepository,
    preferencesRepository: PreferencesRepository,
    private val saveAccount: SaveAccountUseCase,
) : ViewModel() {

    private val accountId: Long = savedStateHandle["accountId"] ?: -1L
    private var loadedAccount: Account? = null
    private var balanceEdited = false

    private val _uiState = MutableStateFlow(
        AccountFormUiState(
            isEditing = accountId > 0L,
            isLoading = accountId > 0L,
            amountUnit = preferencesRepository.amountUnit.value,
        ),
    )
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.amountUnit.collect { unit ->
                _uiState.update { state ->
                    val balance = loadedAccount?.balanceRials
                    state.copy(
                        amountUnit = unit,
                        balanceInput = if (!balanceEdited && balance != null) {
                            UiMoney.inputValue(balance, unit)
                        } else {
                            state.balanceInput
                        },
                    )
                }
            }
        }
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
                accountNumber = account.accountNumber.orEmpty().takeLast(ACCOUNT_SUFFIX_DIGITS),
                balanceInput = UiMoney.inputValue(account.balanceRials, _uiState.value.amountUnit),
                smsSenderIdsInput = account.smsSenderIds.joinToString(", "),
                isActive = account.isActive,
                amountUnit = _uiState.value.amountUnit,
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
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(ACCOUNT_SUFFIX_DIGITS)
        _uiState.update { it.copy(accountNumber = digits, error = null) }
    }

    fun onBalanceChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        balanceEdited = true
        _uiState.update { it.copy(balanceInput = digits, error = null) }
    }

    fun onSmsSenderIdsChange(value: String) {
        _uiState.update { it.copy(smsSenderIdsInput = value.take(400)) }
    }

    /** Appends a suggested sender ID, ignoring one that is already present. */
    fun addSmsSender(sender: String) {
        _uiState.update { state ->
            val current = SmsSenderIds.parse(state.smsSenderIdsInput)
            if (current.any { SmsSenderIds.matches(it, sender) }) {
                state
            } else {
                state.copy(smsSenderIdsInput = (current + sender).joinToString(", "))
            }
        }
    }

    fun onActiveChange(value: Boolean) {
        _uiState.update { it.copy(isActive = value) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.accountNumber.length != ACCOUNT_SUFFIX_DIGITS) {
            _uiState.update {
                it.copy(error = "۵ رقم آخر شماره حساب را کامل وارد کنید.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val editedBalanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L
                val balanceRials = if (state.isEditing && !balanceEdited) {
                    // Toman display floors odd Rial amounts; keep the stored value exact
                    // when the user never touched the balance field.
                    loadedAccount?.balanceRials ?: editedBalanceRials
                } else {
                    editedBalanceRials
                }
                saveAccount(
                    Account(
                        id = if (state.isEditing) accountId else 0L,
                        bankName = state.bankName.orEmpty(),
                        cardNumber = state.cardNumber,
                        accountNumber = state.accountNumber,
                        iban = state.iban.ifBlank { null },
                        balanceRials = balanceRials,
                        smsSenderIds = SmsSenderIds.parse(state.smsSenderIdsInput),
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

    private companion object {
        /** Account SMS are matched on the last five digits of the account number. */
        const val ACCOUNT_SUFFIX_DIGITS = 5
    }
}
