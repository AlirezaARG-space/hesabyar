package ir.hesabyar.app.presentation.sms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.model.UnassignedSms
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.usecase.AssignInboxResult
import ir.hesabyar.app.domain.usecase.AssignInboxSmsUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SmsReviewUiState(
    val inbox: List<UnassignedSms> = emptyList(),
    val reconciliations: List<Reconciliation> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class SmsReviewViewModel @Inject constructor(
    smsInboxRepository: SmsInboxRepository,
    private val reconciliationRepository: ReconciliationRepository,
    accountRepository: AccountRepository,
    private val assignInboxSms: AssignInboxSmsUseCase,
) : ViewModel() {

    private val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = eventsFlow.asSharedFlow()

    val uiState: StateFlow<SmsReviewUiState> = combine(
        smsInboxRepository.observeAll(),
        reconciliationRepository.observePending(),
        accountRepository.observeAccounts(),
    ) { inbox, reconciliations, accounts ->
        SmsReviewUiState(
            inbox = inbox,
            reconciliations = reconciliations,
            accounts = accounts.filter { it.isActive },
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SmsReviewUiState(),
    )

    fun assign(inboxId: Long, accountId: Long) {
        viewModelScope.launch {
            when (val result = assignInboxSms(inboxId, accountId)) {
                is AssignInboxResult.Inserted -> {
                    eventsFlow.emit(
                        if (result.reconciliationQueued) {
                            "تراکنش ثبت شد؛ مغایرت موجودی برای بررسی اضافه شد."
                        } else {
                            "تراکنش با موفقیت ثبت شد."
                        },
                    )
                }
                AssignInboxResult.Duplicate ->
                    eventsFlow.emit("این پیامک قبلاً ثبت شده بود.")
                AssignInboxResult.Missing ->
                    eventsFlow.emit("پیامک یا حساب پیدا نشد.")
            }
        }
    }

    fun applyReconciliation(id: Long) {
        viewModelScope.launch {
            reconciliationRepository.apply(id)
            eventsFlow.emit("موجودی حساب با مقدار بانک به‌روزرسانی شد.")
        }
    }

    fun dismissReconciliation(id: Long) {
        viewModelScope.launch {
            reconciliationRepository.dismiss(id)
            eventsFlow.emit("مغایرت موجودی نادیده گرفته شد.")
        }
    }
}
