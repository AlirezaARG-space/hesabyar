package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.usecase.AddTransactionUseCase
import ir.hesabyar.app.domain.usecase.TransactionDraft
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

data class AddTransactionUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val accounts: List<Account> = emptyList(),
    val selectedAccountId: Long? = null,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val date: JalaliDate = JalaliDate.today(),
    val note: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
)

sealed interface AddTransactionEvent {
    data object Saved : AddTransactionEvent
}

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    preferencesRepository: PreferencesRepository,
    private val addTransaction: AddTransactionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddTransactionUiState())
    val uiState = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AddTransactionEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.amountUnit.collect { unit ->
                _uiState.update { it.copy(amountUnit = unit) }
            }
        }
        viewModelScope.launch {
            accountRepository.observeAccounts().collect { accounts ->
                _uiState.update { state ->
                    val selected = state.selectedAccountId
                        ?.takeIf { id -> accounts.any { it.id == id && it.isActive } }
                        ?: accounts.firstOrNull { it.isActive }?.id
                    state.copy(accounts = accounts, selectedAccountId = selected)
                }
            }
        }
        viewModelScope.launch {
            categoryRepository.observeAll().collect { categories ->
                _uiState.update { it.copy(categories = categories) }
            }
        }
    }

    fun reset() {
        _uiState.update { state ->
            state.copy(
                type = TransactionType.EXPENSE,
                amountInput = "",
                selectedCategoryId = null,
                date = JalaliDate.today(),
                note = "",
                isSaving = false,
                error = null,
            )
        }
    }

    fun onTypeChange(type: TransactionType) {
        if (type == TransactionType.INTERNAL_TRANSFER) return
        _uiState.update { it.copy(type = type, selectedCategoryId = null, error = null) }
    }

    fun onAmountChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(amountInput = digits, error = null) }
    }

    fun onAccountSelected(accountId: Long) {
        _uiState.update { it.copy(selectedAccountId = accountId, error = null) }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update { state ->
            state.copy(
                selectedCategoryId = if (state.selectedCategoryId == categoryId) null else categoryId,
            )
        }
    }

    fun onDateSelected(date: JalaliDate) {
        _uiState.update { it.copy(date = date) }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value.take(120)) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val accountId = state.selectedAccountId
        if (accountId == null) {
            _uiState.update { it.copy(error = "ابتدا یک حساب بانکی اضافه کنید.") }
            return
        }
        val amountRials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
        if (amountRials == null || amountRials <= 0L) {
            _uiState.update { it.copy(error = "یک مبلغ معتبر وارد کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                addTransaction(
                    TransactionDraft(
                        accountId = accountId,
                        type = state.type,
                        amountRials = amountRials,
                        categoryId = state.selectedCategoryId,
                        timestamp = timestampFor(state.date),
                        description = state.note,
                    ),
                )
                _uiState.update { it.copy(isSaving = false) }
                _events.emit(AddTransactionEvent.Saved)
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ثبت تراکنش ناموفق بود.",
                    )
                }
            }
        }
    }

    /** Keeps the current clock time but replaces the calendar day with [date]. */
    private fun timestampFor(date: JalaliDate): Long = date.toLocalDate()
        .atTime(LocalTime.now())
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}
