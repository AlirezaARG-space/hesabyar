package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.ledger.BalanceDeltas
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.DebtLinkRepository
import ir.hesabyar.app.domain.repository.DebtLinkResult
import ir.hesabyar.app.domain.repository.DebtRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.domain.usecase.TransactionDraft
import ir.hesabyar.app.domain.usecase.UpdateTransactionUseCase
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionDetailUiState(
    val isLoading: Boolean = true,
    val transaction: Transaction? = null,
    val isEditing: Boolean = false,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val selectedAccountId: Long? = null,
    val targetAccountId: Long? = null,
    val selectedCategoryId: Long? = null,
    val attachmentUri: String? = null,
    val date: JalaliDate = JalaliDate.today(),
    val note: String = "",
    val trackingCode: String = "",
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val isSaving: Boolean = false,
    val error: String? = null,
    val deleted: Boolean = false,
    val debts: List<Debt> = emptyList(),
    /** Transient feedback from linking/unlinking this expense to a debt. */
    val linkMessage: String? = null,
    /** Transient feedback after choosing a category directly on the detail screen. */
    val categoryMessage: String? = null
) {
    val isTransfer: Boolean get() = type == TransactionType.INTERNAL_TRANSFER
    val linkedDebt: Debt?
        get() = transaction?.debtId?.let { debtId -> debts.firstOrNull { it.id == debtId } }
    val targetAccounts: List<Account>
        get() = accounts.filter { it.isActive && it.id != selectedAccountId }
    val sourceBalanceRials: Long
        get() = accounts.firstOrNull { it.id == selectedAccountId }?.balanceRials ?: 0L

    /** Balance plus any remaining overdraft credit on a current account. */
    val sourceAvailableRials: Long
        get() = accounts.firstOrNull { it.id == selectedAccountId }
            ?.let { OverdraftPolicy.availableSpendRials(it) } ?: 0L
}

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    preferencesRepository: PreferencesRepository,
    private val updateTransaction: UpdateTransactionUseCase,
    debtRepository: DebtRepository,
    private val debtLinkRepository: DebtLinkRepository
) : ViewModel() {

    private val transactionId: Long = savedStateHandle[ARG_TRANSACTION_ID] ?: -1L

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState.asStateFlow()

    /** Tracks a newly committed private receipt if the edit save fails afterwards, so Cancel cleans it up. */
    private var sessionCommittedUri: String? = null

    init {
        viewModelScope.launch {
            transactionRepository.observeById(transactionId).collect { transaction ->
                _uiState.update { it.copy(transaction = transaction, isLoading = false) }
            }
        }
        viewModelScope.launch {
            accountRepository.observeAccounts().collect { accounts ->
                _uiState.update { it.copy(accounts = accounts) }
            }
        }
        viewModelScope.launch {
            categoryRepository.observeAll().collect { categories ->
                _uiState.update { it.copy(categories = categories) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.amountUnit.collect { unit ->
                _uiState.update { it.copy(amountUnit = unit) }
            }
        }
        viewModelScope.launch {
            debtRepository.observeAll().collect { debts ->
                // Unsettled debts first so the picker puts usable choices on top.
                val sorted = debts.sortedWith(
                    compareBy<Debt> { (it.totalAmountRials - it.paidAmountRials) <= 0L }
                        .thenBy { it.id }
                )
                _uiState.update { it.copy(debts = sorted) }
            }
        }
    }

    /**
     * Manually links this expense to [debtId]. If it was already linked, the old link is released
     * first so tapping another debt in the picker changes the link.
     */
    fun linkDebt(debtId: Long) {
        val transaction = _uiState.value.transaction ?: return
        viewModelScope.launch {
            if (transaction.debtId != null) {
                val unlinked = debtLinkRepository.unlink(transaction.id)
                if (unlinked is DebtLinkResult.Failed) {
                    _uiState.update { it.copy(linkMessage = unlinked.message) }
                    return@launch
                }
            }
            _uiState.update {
                it.copy(
                    linkMessage = when (val result = debtLinkRepository.link(transaction.id, debtId)) {
                        is DebtLinkResult.Linked -> "این تراکنش به بدهی وصل شد."
                        is DebtLinkResult.Failed -> result.message
                        else -> null
                    }
                )
            }
        }
    }

    /** Removes this expense's debt link and releases the amount it had added to the debt. */
    fun unlinkDebt() {
        val transaction = _uiState.value.transaction ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    linkMessage = when (val result = debtLinkRepository.unlink(transaction.id)) {
                        is DebtLinkResult.Unlinked -> "ارتباط این تراکنش با بدهی حذف شد."
                        is DebtLinkResult.Failed -> result.message
                        else -> null
                    }
                )
            }
        }
    }

    fun clearLinkMessage() {
        _uiState.update { it.copy(linkMessage = null) }
    }

    /**
     * Saves a category directly from the detail screen (opened for example from the new
     * transaction notification) without entering the full edit form. Only a category matching
     * the transaction's own type is accepted; all other fields stay untouched.
     */
    fun setCategory(categoryId: Long) {
        val state = _uiState.value
        val transaction = state.transaction ?: return
        if (state.isSaving || transaction.type == TransactionType.INTERNAL_TRANSFER) return
        val category = state.categories.firstOrNull {
            it.id == categoryId && it.type == transaction.type
        } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null, categoryMessage = null) }
            try {
                updateTransaction(
                    transaction.id,
                    TransactionDraft(
                        accountId = transaction.accountId,
                        type = transaction.type,
                        amountRials = transaction.amountRials,
                        categoryId = category.id,
                        timestamp = transaction.timestamp,
                        description = transaction.description.orEmpty(),
                        targetAccountId = transaction.targetAccountId,
                        attachmentUri = transaction.attachmentUri,
                        trackingCode = transaction.trackingCode
                    )
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        categoryMessage = "دسته‌بندی ثبت شد: ${category.name}"
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ثبت دسته‌بندی ناموفق بود."
                    )
                }
            }
        }
    }

    fun clearCategoryMessage() {
        _uiState.update { it.copy(categoryMessage = null) }
    }

    fun startEdit() {
        val transaction = _uiState.value.transaction ?: return
        sessionCommittedUri = null
        _uiState.update { state ->
            state.copy(
                isEditing = true,
                type = transaction.type,
                amountInput = MoneyFormatter.toUnitValue(
                    transaction.amountRials,
                    state.amountUnit
                ).toString(),
                selectedAccountId = transaction.accountId,
                targetAccountId = transaction.targetAccountId,
                selectedCategoryId = transaction.categoryId,
                attachmentUri = transaction.attachmentUri,
                date = JalaliDate.fromEpochMillis(transaction.timestamp),
                note = transaction.description.orEmpty(),
                trackingCode = transaction.trackingCode.orEmpty(),
                error = null
            )
        }
    }

    fun cancelEdit(context: android.content.Context? = null) {
        if (context != null) {
            ir.hesabyar.app.data.receipt.ReceiptStorage.deleteStaged(context, _uiState.value.attachmentUri)
            sessionCommittedUri?.let { orphan ->
                if (orphan != _uiState.value.transaction?.attachmentUri) {
                    ir.hesabyar.app.data.receipt.ReceiptStorage.deletePrivate(context, orphan)
                }
                sessionCommittedUri = null
            }
        }
        _uiState.update { it.copy(isEditing = false, error = null) }
    }

    fun onTypeChange(type: TransactionType) {
        _uiState.update { state ->
            val target = if (type == TransactionType.INTERNAL_TRANSFER) {
                state.targetAccountId?.takeIf { it != state.selectedAccountId }
                    ?: state.accounts.firstOrNull {
                        it.isActive && it.id != state.selectedAccountId
                    }?.id
            } else {
                null
            }
            state.copy(
                type = type,
                selectedCategoryId = null,
                targetAccountId = target,
                error = null
            )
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
            state.copy(selectedAccountId = accountId, targetAccountId = target, error = null)
        }
    }

    fun onTargetAccountSelected(accountId: Long) {
        _uiState.update { it.copy(targetAccountId = accountId, error = null) }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update { state ->
            state.copy(
                selectedCategoryId = if (state.selectedCategoryId == categoryId) null else categoryId
            )
        }
    }

    fun onAttachmentChange(uri: String?) {
        _uiState.update { it.copy(attachmentUri = uri, error = null) }
    }

    fun applyOcrResult(result: ir.hesabyar.app.domain.ocr.ReceiptOcrResult) {
        _uiState.update { state ->
            val newAmount = result.amountRials?.let { rials ->
                MoneyFormatter.toUnitValue(rials, state.amountUnit).takeIf { it > 0L }?.toString()
            } ?: state.amountInput
            val newDate = result.date?.takeIf { it.startOfDayMillis() <= JalaliDate.today().endOfDayMillis() }
                ?: state.date
            val newNote = if (state.note.isBlank() && !result.suggestedNote.isNullOrBlank()) {
                result.suggestedNote.take(120)
            } else {
                state.note
            }
            val newTrackingCode = if (state.trackingCode.isBlank() && !result.trackingCode.isNullOrBlank()) {
                PersianDigits.normalize(result.trackingCode)
                    .filter { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' || it == '/' }
                    .take(40)
            } else {
                state.trackingCode
            }
            state.copy(
                amountInput = newAmount,
                date = newDate,
                note = newNote,
                trackingCode = newTrackingCode,
                error = null
            )
        }
    }

    fun onDateSelected(date: JalaliDate) {
        _uiState.update { it.copy(date = date) }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value.take(120)) }
    }

    fun onTrackingCodeChange(value: String) {
        val normalized = PersianDigits.normalize(value)
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' || it == '/' }
            .take(40)
        _uiState.update { it.copy(trackingCode = normalized, error = null) }
    }

    fun save(context: android.content.Context? = null) {
        val state = _uiState.value
        val transaction = state.transaction ?: return
        if (state.isSaving) return

        val accountId = state.selectedAccountId
        if (accountId == null) {
            _uiState.update { it.copy(error = "حساب را انتخاب کنید.") }
            return
        }
        if (state.isTransfer && state.targetAccountId == null) {
            _uiState.update { it.copy(error = "حساب مقصد را انتخاب کنید.") }
            return
        }
        if (state.isTransfer && state.targetAccountId == accountId) {
            _uiState.update { it.copy(error = "حساب مبدأ و مقصد نمی‌توانند یکسان باشند.") }
            return
        }
        val amountRials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
        if (amountRials == null || amountRials <= 0L) {
            _uiState.update { it.copy(error = "مبلغ را درست وارد کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val previousAttachment = transaction.attachmentUri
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
                    _uiState.update { it.copy(attachmentUri = committed) }
                    committed
                } else {
                    state.attachmentUri
                }
                updateTransaction(
                    transaction.id,
                    TransactionDraft(
                        accountId = accountId,
                        type = state.type,
                        amountRials = amountRials,
                        categoryId = if (state.isTransfer) null else state.selectedCategoryId,
                        timestamp = timestampFor(state.date, transaction.timestamp),
                        description = state.note,
                        targetAccountId = if (state.isTransfer) state.targetAccountId else null,
                        attachmentUri = finalAttachmentUri,
                        trackingCode = state.trackingCode.ifBlank { null }
                    )
                )
                sessionCommittedUri = null
                if (context != null && !previousAttachment.isNullOrBlank() &&
                    previousAttachment != finalAttachmentUri
                ) {
                    ir.hesabyar.app.data.receipt.ReceiptStorage.deletePrivate(context, previousAttachment)
                }
                _uiState.update { it.copy(isSaving = false, isEditing = false, attachmentUri = finalAttachmentUri) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                ir.hesabyar.app.data.debug.AppLogStore.error("TxEdit", "Edit transaction failed", throwable)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ویرایش تراکنش ناموفق بود."
                    )
                }
            }
        }
    }

    fun delete(context: android.content.Context? = null) {
        val transaction = _uiState.value.transaction ?: return
        viewModelScope.launch {
            try {
                // Deleting an income/transfer-in lowers a balance; refuse if that would break
                // the account's overdraft rules.
                val accountsById = _uiState.value.accounts.associateBy { it.id }
                val deltasByAccount = BalanceDeltas.forTransaction(transaction)
                    .groupBy { it.accountId }
                    .mapValues { (_, deltas) -> deltas.sumOf { it.deltaRials } }
                for ((accountId, delta) in deltasByAccount) {
                    if (delta < 0L) continue
                    val account = accountsById[accountId]
                        ?: accountRepository.getAccount(accountId)
                        ?: continue
                    val projected = account.balanceRials - delta
                    OverdraftPolicy.violationMessage(account, projected)?.let { message ->
                        _uiState.update {
                            it.copy(error = "حذف این تراکنش ممکن نیست: $message")
                        }
                        return@launch
                    }
                }
                transactionRepository.delete(transaction)
                if (context != null) {
                    ir.hesabyar.app.data.receipt.ReceiptStorage.deletePrivate(context, transaction.attachmentUri)
                }
                _uiState.update { it.copy(deleted = true) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(error = throwable.message ?: "حذف تراکنش ناموفق بود.")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    /** Keeps the original clock time unless the Jalali day actually changed. */
    private fun timestampFor(date: JalaliDate, originalTimestamp: Long): Long {
        val originalDate = JalaliDate.fromEpochMillis(originalTimestamp)
        if (originalDate == date) return originalTimestamp
        return date.toLocalDate()
            .atTime(LocalTime.now())
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    companion object {
        const val ARG_TRANSACTION_ID = "transactionId"
    }
}
