package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.category.CategoryRules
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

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
    val date: JalaliDate = JalaliDate.today(),
    val note: String = "",
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val isSaving: Boolean = false,
    val error: String? = null,
    val deleted: Boolean = false,
    val debts: List<Debt> = emptyList(),
    /** Transient feedback from linking/unlinking this expense to a debt. */
    val linkMessage: String? = null,
    /** Transient feedback after choosing a category directly on the detail screen. */
    val categoryMessage: String? = null,
    /** True while the category picker bottom sheet is visible. */
    val isCategoryPickerOpen: Boolean = false,
    /** Error shown inside the picker; a failed save keeps the sheet open. */
    val categoryError: String? = null,
    /** Recently used category ids of the same type, for the picker's shortcut section. */
    val recentCategoryIds: List<Long> = emptyList(),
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
    private val categoryRepository: CategoryRepository,
    preferencesRepository: PreferencesRepository,
    private val updateTransaction: UpdateTransactionUseCase,
    debtRepository: DebtRepository,
    private val debtLinkRepository: DebtLinkRepository,
) : ViewModel() {

    private val transactionId: Long = savedStateHandle[ARG_TRANSACTION_ID] ?: -1L
    private val openPickerOnLoad: Boolean =
        savedStateHandle[ARG_OPEN_CATEGORY_PICKER] ?: false
    private var autoOpenHandled = false

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            transactionRepository.observeById(transactionId).collect { transaction ->
                var openPickerNow = false
                _uiState.update { state ->
                    var next = state.copy(transaction = transaction, isLoading = false)
                    if (openPickerOnLoad && !autoOpenHandled && transaction != null) {
                        if (transaction.categoryId == null &&
                            transaction.type != TransactionType.INTERNAL_TRANSFER
                        ) {
                            next = next.copy(
                                isCategoryPickerOpen = true,
                                categoryError = null,
                            )
                            openPickerNow = true
                        }
                    }
                    next
                }
                if (openPickerOnLoad && !autoOpenHandled && transaction != null) {
                    autoOpenHandled = true
                    if (openPickerNow) loadRecentCategories(transaction.type)
                }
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
                        .thenBy { it.id },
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
                    },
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
                    },
                )
            }
        }
    }

    fun clearLinkMessage() {
        _uiState.update { it.copy(linkMessage = null) }
    }

    /** Opens the searchable category picker sheet for this transaction. */
    fun openCategoryPicker() {
        val state = _uiState.value
        val transaction = state.transaction ?: return
        if (state.isSaving) return
        if (transaction.type == TransactionType.INTERNAL_TRANSFER) return
        _uiState.update { it.copy(isCategoryPickerOpen = true, categoryError = null) }
        loadRecentCategories(transaction.type)
    }

    /** Closes the picker unless a save is in flight. */
    fun dismissCategoryPicker() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isCategoryPickerOpen = false, categoryError = null) }
    }

    fun clearCategoryError() {
        _uiState.update { it.copy(categoryError = null) }
    }

    /**
     * Saves a category directly from the picker (opened for example from the new transaction
     * notification) without entering the full edit form. On success the sheet closes and
     * [TransactionDetailUiState.categoryMessage] becomes «ثبت شد»; on failure the sheet stays
     * open with [TransactionDetailUiState.categoryError]. Only a category matching the
     * transaction's own type is accepted and all other fields stay untouched.
     */
    fun setCategory(categoryId: Long) {
        val state = _uiState.value
        val transaction = state.transaction ?: return
        if (state.isSaving || transaction.type == TransactionType.INTERNAL_TRANSFER) return
        val category = state.categories.firstOrNull {
            it.id == categoryId && it.type == transaction.type
        } ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    error = null,
                    categoryError = null,
                    categoryMessage = null,
                )
            }
            saveCategory(transaction, category)
        }
    }

    /**
     * Creates a custom category for this transaction's type with an automatically picked icon
     * and immediately saves it as the transaction's category.
     */
    fun createCategoryAndSelect(rawName: String) {
        val state = _uiState.value
        val transaction = state.transaction ?: return
        if (state.isSaving || transaction.type == TransactionType.INTERNAL_TRANSFER) return
        val name = rawName.trim().replace(WHITESPACE, " ")
        if (name.isEmpty()) {
            _uiState.update { it.copy(categoryError = "نام دسته‌بندی را وارد کنید.") }
            return
        }
        if (name.length > MAX_CATEGORY_NAME_LENGTH) {
            _uiState.update {
                it.copy(categoryError = "نام دسته‌بندی حداکثر $MAX_CATEGORY_NAME_LENGTH نویسه باشد.")
            }
            return
        }
        if (state.categories.any { it.type == transaction.type && it.name.trim() == name }) {
            _uiState.update { it.copy(categoryError = "این دسته‌بندی از قبل وجود دارد.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    error = null,
                    categoryError = null,
                    categoryMessage = null,
                )
            }
            try {
                val draft = Category(
                    name = name,
                    iconName = CategoryRules.suggestIconName(name, transaction.type),
                    type = transaction.type,
                )
                val id = categoryRepository.insert(draft)
                if (id <= 0L) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            categoryError = "این دسته‌بندی از قبل وجود دارد.",
                        )
                    }
                    return@launch
                }
                saveCategory(transaction, draft.copy(id = id))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        categoryError = throwable.message ?: "ساخت دسته‌بندی ناموفق بود.",
                    )
                }
            }
        }
    }

    private suspend fun saveCategory(transaction: Transaction, category: Category) {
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
                ),
            )
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isCategoryPickerOpen = false,
                    categoryError = null,
                    categoryMessage = CATEGORY_SAVED_MESSAGE,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            // Keep the picker open so the user can retry or pick another category.
            _uiState.update {
                it.copy(
                    isSaving = false,
                    categoryError = throwable.message ?: "ثبت دسته‌بندی ناموفق بود.",
                )
            }
        }
    }

    private fun loadRecentCategories(type: TransactionType) {
        viewModelScope.launch {
            val recent = runCatching {
                transactionRepository.recentCategoryIds(type, RECENT_CATEGORY_LIMIT)
            }.getOrDefault(emptyList())
            _uiState.update { it.copy(recentCategoryIds = recent) }
        }
    }

    fun clearCategoryMessage() {
        _uiState.update { it.copy(categoryMessage = null) }
    }

    fun startEdit() {
        val transaction = _uiState.value.transaction ?: return
        _uiState.update { state ->
            state.copy(
                isEditing = true,
                type = transaction.type,
                amountInput = MoneyFormatter.toUnitValue(
                    transaction.amountRials,
                    state.amountUnit,
                ).toString(),
                selectedAccountId = transaction.accountId,
                targetAccountId = transaction.targetAccountId,
                selectedCategoryId = transaction.categoryId,
                date = JalaliDate.fromEpochMillis(transaction.timestamp),
                note = transaction.description.orEmpty(),
                error = null,
            )
        }
    }

    fun cancelEdit() {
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
                error = null,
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
        val amountRials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
        if (amountRials == null || amountRials <= 0L) {
            _uiState.update { it.copy(error = "مبلغ را درست وارد کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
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
                    ),
                )
                _uiState.update { it.copy(isSaving = false, isEditing = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ویرایش تراکنش ناموفق بود.",
                    )
                }
            }
        }
    }

    fun delete() {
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
        const val ARG_OPEN_CATEGORY_PICKER = "openCategoryPicker"
        const val RECENT_CATEGORY_LIMIT = 6
        const val MAX_CATEGORY_NAME_LENGTH = 30
        const val CATEGORY_SAVED_MESSAGE = "ثبت شد"
        private val WHITESPACE = Regex("\\s+")
    }
}
