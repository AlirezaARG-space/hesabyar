package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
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
    val targetAccountId: Long? = null,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val attachmentUri: String? = null,
    val trackingCode: String = "",
    val date: JalaliDate = JalaliDate.today(),
    val note: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
) {
    val isTransfer: Boolean get() = type == TransactionType.INTERNAL_TRANSFER

    /** Destination choices: every active account except the current source. */
    val targetAccounts: List<Account>
        get() = accounts.filter { it.isActive && it.id != selectedAccountId }

    val sourceBalanceRials: Long
        get() = accounts.firstOrNull { it.id == selectedAccountId }?.balanceRials ?: 0L

    /** Balance plus any remaining overdraft credit on a current account. */
    val sourceAvailableRials: Long
        get() = accounts.firstOrNull { it.id == selectedAccountId }
            ?.let { OverdraftPolicy.availableSpendRials(it) } ?: 0L
}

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

    /** Tracks a private receipt committed during a save attempt whose DB insert failed, so Cancel cleans it up. */
    private var sessionCommittedUri: String? = null

    init {
        viewModelScope.launch {
            preferencesRepository.amountUnit.collect { unit ->
                _uiState.update { it.copy(amountUnit = unit) }
            }
        }
        viewModelScope.launch {
            accountRepository.observeAccounts().collect { accounts ->
                _uiState.update { state ->
                    val active = accounts.filter { it.isActive }
                    val selected = state.selectedAccountId
                        ?.takeIf { id -> active.any { it.id == id } }
                        ?: active.firstOrNull()?.id
                    val target = state.targetAccountId
                        ?.takeIf { id -> active.any { it.id == id } && id != selected }
                        ?: active.firstOrNull { it.id != selected }?.id
                    val selectedAccount = accounts.firstOrNull { it.id == selected }
                    state.copy(
                        accounts = accounts,
                        selectedAccountId = selected,
                        targetAccountId = target,
                    )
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
        sessionCommittedUri = null
        _uiState.update { state ->
            state.copy(
                type = TransactionType.EXPENSE,
                amountInput = "",
                selectedCategoryId = null,
                attachmentUri = null,
                trackingCode = "",
                targetAccountId = state.accounts.firstOrNull {
                    it.isActive && it.id != state.selectedAccountId
                }?.id,
                date = JalaliDate.today(),
                note = "",
                isSaving = false,
                error = null,
            )
        }
    }

    fun onTypeChange(type: TransactionType) {
        _uiState.update { state ->
            val target = if (type == TransactionType.INTERNAL_TRANSFER) {
                state.targetAccountId
                    ?.takeIf { id -> id != state.selectedAccountId }
                    ?: state.accounts.firstOrNull {
                        it.isActive && it.id != state.selectedAccountId
                    }?.id
            } else {
                state.targetAccountId
            }
            state.copy(type = type, selectedCategoryId = null, targetAccountId = target, error = null)
        }
    }

    fun onAmountChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(amountInput = digits, error = null) }
    }

    fun onAccountSelected(accountId: Long) {
        _uiState.update { state ->
            val target = state.targetAccountId
                ?.takeIf { it != accountId }
                ?: state.accounts.firstOrNull { it.isActive && it.id != accountId }?.id
            state.copy(
                selectedAccountId = accountId,
                targetAccountId = target,
                error = null,
            )
        }
    }

    fun onTargetAccountSelected(accountId: Long) {
        _uiState.update { it.copy(targetAccountId = accountId, error = null) }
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

    fun onAttachmentChange(uri: String?) {
        _uiState.update { it.copy(attachmentUri = uri, error = null) }
    }

    fun onTrackingCodeChange(value: String) {
        val normalized = PersianDigits.normalize(value)
            .filter { it.isLetterOrDigit() || it in ".-/_" }
            .take(40)
        _uiState.update { it.copy(trackingCode = normalized, error = null) }
    }

    fun applyOcrResult(result: ir.hesabyar.app.domain.ocr.ReceiptOcrResult) {
        _uiState.update { state ->
            val newAmount = result.amountRials?.let { rials ->
                MoneyFormatter.toUnitValue(rials, state.amountUnit).takeIf { it > 0L }?.toString()
            } ?: state.amountInput
            val newDate = result.date?.takeIf { it.startOfDayMillis() <= JalaliDate.today().endOfDayMillis() }
                ?: state.date
            val newTracking = if (state.trackingCode.isBlank() && !result.trackingCode.isNullOrBlank()) {
                PersianDigits.normalize(result.trackingCode)
                    .filter { it.isLetterOrDigit() || it in ".-/_" }
                    .take(40)
            } else {
                state.trackingCode
            }
            val newNote = if (state.note.isBlank() && !result.suggestedNote.isNullOrBlank()) {
                result.suggestedNote.take(120)
            } else {
                state.note
            }
            state.copy(
                amountInput = newAmount,
                date = newDate,
                trackingCode = newTracking,
                note = newNote,
                error = null,
            )
        }
    }

    fun save(context: android.content.Context? = null) {
        val state = _uiState.value
        if (state.isSaving) return

        val accountId = state.selectedAccountId
        if (accountId == null) {
            _uiState.update { it.copy(error = "ابتدا یک حساب بانکی اضافه کنید.") }
            return
        }
        if (state.isTransfer) {
            val targetId = state.targetAccountId
            if (targetId == null) {
                _uiState.update { it.copy(error = "حساب مقصد را انتخاب کنید.") }
                return
            }
            if (targetId == accountId) {
                _uiState.update { it.copy(error = "حساب مبدأ و مقصد باید متفاوت باشند.") }
                return
            }
        }
        val amountRials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
        if (amountRials == null || amountRials <= 0L) {
            _uiState.update { it.copy(error = "یک مبلغ معتبر وارد کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val finalAttachmentUri = if (context != null && !state.attachmentUri.isNullOrBlank()) {
                    val wasStaged = ir.hesabyar.app.data.receipt.ReceiptStorage
                        .isStagedUri(context, state.attachmentUri)
                    val committed = ir.hesabyar.app.data.receipt.ReceiptStorage
                        .commitToPrivate(context, state.attachmentUri)
                    if (committed == null) {
                        error("ذخیره تصویر رسید در فضای خصوصی برنامه ناموفق بود.")
                    }
                    if (wasStaged) {
                        sessionCommittedUri = committed
                    }
                    ir.hesabyar.app.data.debug.AppLogStore.info("Receipt", "Committed privately on save: $committed")
                    _uiState.update { it.copy(attachmentUri = committed) }
                    committed
                } else {
                    state.attachmentUri
                }
                addTransaction(
                    TransactionDraft(
                        accountId = accountId,
                        type = state.type,
                        amountRials = amountRials,
                        categoryId = if (state.isTransfer) null else state.selectedCategoryId,
                        timestamp = timestampFor(state.date),
                        description = state.note,
                        targetAccountId = if (state.isTransfer) state.targetAccountId else null,
                        attachmentUri = finalAttachmentUri,
                        trackingCode = state.trackingCode,
                    ),
                )
                sessionCommittedUri = null
                _uiState.update { it.copy(isSaving = false, attachmentUri = finalAttachmentUri) }
                _events.emit(AddTransactionEvent.Saved)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                ir.hesabyar.app.data.debug.AppLogStore.error("TxSave", "Add transaction failed", throwable)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ثبت تراکنش ناموفق بود.",
                    )
                }
            }
        }
    }

    /** Cleans up any staged cache file or private file committed during a failed save attempt. */
    fun cleanupUncommitted(context: android.content.Context) {
        ir.hesabyar.app.data.receipt.ReceiptStorage.deleteStaged(context, _uiState.value.attachmentUri)
        sessionCommittedUri?.let { orphan ->
            ir.hesabyar.app.data.receipt.ReceiptStorage.deletePrivate(context, orphan)
            sessionCommittedUri = null
        }
    }

    /** Keeps the current clock time but replaces the calendar day with [date]. */
    private fun timestampFor(date: JalaliDate): Long = date.toLocalDate()
        .atTime(LocalTime.now())
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}
