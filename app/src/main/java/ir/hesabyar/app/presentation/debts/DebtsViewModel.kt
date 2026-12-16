package ir.hesabyar.app.presentation.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.analytics.DebtCalculator
import ir.hesabyar.app.domain.analytics.DebtSummary
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.DebtRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One debt, already reduced to what the list renders. */
data class DebtRow(
    val id: Long,
    val title: String,
    val creditor: String?,
    val kind: DebtKind,
    val accountId: Long?,
    val accountLabel: String?,
    val totalRials: Long,
    val paidRials: Long,
    val remainingRials: Long,
    val paidPercent: Int,
    val progressFraction: Float,
    val dueDate: JalaliDate?,
    val daysLeft: Long?,
    val isContinuous: Boolean,
    val isSettled: Boolean,
    val isOverdue: Boolean,
    val isDueToday: Boolean,
    val createdAt: Long,
)

data class DebtsUiState(
    val isLoading: Boolean = true,
    val rows: List<DebtRow> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val summary: DebtSummary = DebtSummary(),
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val privacyMode: Boolean = false,
)

/**
 * Debts the user owes: bank loans linked to an account, personal debts, due-dated or continuous.
 *
 * Remaining, percentages, days left and overdue state all come from [DebtCalculator]; this view
 * model only validates input, maps persisted rows and forwards edits. Repayments add on top of
 * the paid amount (capped at the original debt) and are recorded by hand, like savings goals.
 */
@HiltViewModel
class DebtsViewModel @Inject constructor(
    private val debtRepository: DebtRepository,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<DebtsUiState> = combine(
        debtRepository.observeAll(),
        accountRepository.observeAccounts(),
        preferencesRepository.amountUnit,
        preferencesRepository.privacyMode,
    ) { debts, accounts, amountUnit, privacyMode ->
        val today = JalaliDate.today()
        val accountsById = accounts.associateBy { it.id }
        val rows = debts
            .map { debt -> debt.toRow(accountsById[debt.accountId], today) }
            .sortedWith(
                compareBy<DebtRow> { it.isSettled }
                    .thenBy { it.dueDate == null }
                    .thenBy { it.dueDate }
                    .thenBy { it.id },
            )
        DebtsUiState(
            isLoading = false,
            rows = rows,
            accounts = accounts,
            summary = DebtCalculator.summarize(debts, today),
            amountUnit = amountUnit,
            privacyMode = privacyMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebtsUiState(),
    )

    /**
     * Creates a debt when [id] is 0, otherwise edits it. A due-dated debt requires [dueDate]; a
     * continuous debt stores no due date. Linked accounts only apply to bank debts.
     */
    fun saveDebt(
        id: Long,
        title: String,
        creditor: String?,
        kind: DebtKind,
        accountId: Long?,
        totalRials: Long,
        paidRials: Long,
        isContinuous: Boolean,
        dueDate: JalaliDate?,
        createdAt: Long = 0L,
    ) {
        val cleanTitle = title.trim()
        val error = when {
            cleanTitle.isEmpty() -> "عنوان بدهی را وارد کنید."
            totalRials <= 0L -> "مبلغ بدهی باید بیشتر از صفر باشد."
            paidRials < 0L -> "مبلغ پرداختی نمی‌تواند منفی باشد."
            paidRials > totalRials -> "مبلغ پرداختی نمی‌تواند از اصل بدهی بیشتر باشد."
            !isContinuous && dueDate == null -> "تاریخ سررسید را انتخاب کنید یا بدهی را مستمر کنید."
            else -> null
        }
        if (error != null) {
            viewModelScope.launch { eventsFlow.emit(error) }
            return
        }

        viewModelScope.launch {
            val cleanAccountId = if (kind == DebtKind.BANK) {
                accountId?.takeIf { candidate -> accountRepository.getAccounts().any { it.id == candidate } }
            } else {
                null
            }
            val timestamp = if (id == 0L) {
                System.currentTimeMillis()
            } else {
                createdAt.takeIf { it > 0L } ?: debtRepository.getById(id)?.createdAt ?: 0L
            }
            debtRepository.upsert(
                Debt(
                    id = id,
                    title = cleanTitle,
                    creditor = creditor?.trim()?.takeIf { it.isNotEmpty() },
                    kind = kind,
                    accountId = cleanAccountId,
                    totalAmountRials = totalRials,
                    paidAmountRials = paidRials,
                    isContinuous = isContinuous,
                    dueTimestamp = if (isContinuous) null else dueDate?.startOfDayMillis(),
                    createdAt = timestamp,
                ),
            )
            eventsFlow.emit(if (id == 0L) "بدهی ثبت شد." else "بدهی به‌روزرسانی شد.")
        }
    }

    fun deleteDebt(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            debtRepository.deleteById(id)
            eventsFlow.emit("بدهی حذف شد.")
        }
    }

    /**
     * Adds a repayment on top of the paid amount; never more than what is still remaining.
     *
     * When [fromAccountId] is set the same amount is also recorded as an `EXPENSE` transaction on
     * that active account («بازپرداخت بدهی — <title>»), so the account balance reflects the
     * payment. The transaction is created after validating the account and is deleted again if
     * updating the debt fails, keeping the two sides in step.
     */
    fun addPayment(id: Long, amountRials: Long, fromAccountId: Long? = null) {
        if (amountRials <= 0L) {
            viewModelScope.launch { eventsFlow.emit("مبلغ پرداخت باید بیشتر از صفر باشد.") }
            return
        }
        viewModelScope.launch {
            val debt = debtRepository.getById(id)
            if (debt == null) {
                eventsFlow.emit("بدهی پیدا نشد.")
                return@launch
            }
            val status = DebtCalculator.status(debt)
            if (status.isSettled) {
                eventsFlow.emit("این بدهی قبلاً تسویه شده است.")
                return@launch
            }
            if (amountRials > status.remainingRials) {
                eventsFlow.emit("مبلغ پرداخت از باقی‌ماندهٔ بدهی بیشتر است.")
                return@launch
            }

            var createdTransaction: Transaction? = null
            if (fromAccountId != null) {
                val account = accountRepository.getAccount(fromAccountId)
                if (account == null) {
                    eventsFlow.emit("حساب انتخاب‌شده پیدا نشد.")
                    return@launch
                }
                if (!account.isActive) {
                    eventsFlow.emit("این حساب غیرفعال است.")
                    return@launch
                }
                val transaction = Transaction(
                    accountId = fromAccountId,
                    type = TransactionType.EXPENSE,
                    amountRials = amountRials,
                    categoryId = null,
                    timestamp = System.currentTimeMillis(),
                    description = "بازپرداخت بدهی — ${debt.title}",
                    isManual = true,
                )
                val newId = runCatching { transactionRepository.add(transaction) }
                    .getOrElse { error ->
                        if (error is CancellationException) throw error
                        eventsFlow.emit("ثبت تراکنش پرداخت انجام نشد.")
                        return@launch
                    }
                createdTransaction = transaction.copy(id = newId)
            }

            val settled = amountRials == status.remainingRials
            try {
                debtRepository.addPayment(id, amountRials)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Roll back the expense so a failed debt update cannot leave a stray charge.
                createdTransaction?.let { transaction ->
                    runCatching { transactionRepository.delete(transaction) }
                }
                eventsFlow.emit("ثبت پرداخت انجام نشد.")
                return@launch
            }
            val charged = createdTransaction != null
            eventsFlow.emit(
                when {
                    settled && charged -> "بدهی تسویه شد و پرداخت از حساب ثبت شد."
                    settled -> "بدهی تسویه شد."
                    charged -> "پرداخت ثبت شد و از حساب کم شد."
                    else -> "پرداخت ثبت شد."
                },
            )
        }
    }

    private fun Debt.toRow(account: Account?, today: JalaliDate): DebtRow {
        val status = DebtCalculator.status(this, today)
        return DebtRow(
            id = id,
            title = title,
            creditor = creditor?.takeIf { it.isNotBlank() },
            kind = kind,
            accountId = accountId,
            accountLabel = account?.let { linked ->
                "${linked.bankName} ${PersianDigits.toPersian(linked.lastFourDigits)}".trim()
            },
            totalRials = totalAmountRials,
            paidRials = paidAmountRials,
            remainingRials = status.remainingRials,
            paidPercent = status.paidPercent,
            progressFraction = status.progressFraction,
            dueDate = dueTimestamp?.let { JalaliDate.fromEpochMillis(it) },
            daysLeft = status.daysLeft,
            isContinuous = isContinuous || dueTimestamp == null,
            isSettled = status.isSettled,
            isOverdue = status.isOverdue,
            isDueToday = status.isDueToday,
            createdAt = createdAt,
        )
    }
}
