package ir.hesabyar.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.domain.usecase.HistoricalSmsSyncUseCase
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SmsSyncUiState(
    val isSyncing: Boolean = false,
    val summary: SmsSyncSummary? = null,
    val error: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    smsInboxRepository: SmsInboxRepository,
    reconciliationRepository: ReconciliationRepository,
    private val historicalSmsSync: HistoricalSmsSyncUseCase,
    private val accountRepository: AccountRepository,
    private val saveAccount: SaveAccountUseCase,
) : ViewModel() {

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit

    val autoApplySmsBalance: StateFlow<Boolean> = preferencesRepository.autoApplySmsBalance

    /** Senders of bank-like messages that no account claims yet. */
    val detectedSenders = preferencesRepository.detectedSenders

    val accounts: StateFlow<List<Account>> = accountRepository.observeAccounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val messagesFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = messagesFlow.asSharedFlow()

    val pendingReviewCount: StateFlow<Int> = combine(
        smsInboxRepository.observeCount(),
        reconciliationRepository.observePendingCount(),
    ) { inbox, reconciliations -> inbox + reconciliations }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    private val syncStateFlow = MutableStateFlow(SmsSyncUiState())
    val syncState: StateFlow<SmsSyncUiState> = syncStateFlow.asStateFlow()

    fun setAmountUnit(unit: AmountUnit) {
        preferencesRepository.setAmountUnit(unit)
    }

    fun setAutoApplySmsBalance(enabled: Boolean) {
        preferencesRepository.setAutoApplySmsBalance(enabled)
    }

    /** Adds a detected sender ID to an account and removes it from the suggestion list. */
    fun addSenderToAccount(sender: String, accountId: Long) {
        viewModelScope.launch {
            val account = accountRepository.getAccount(accountId) ?: return@launch
            if (account.smsSenderIds.any { SmsSenderIds.matches(it, sender) }) {
                preferencesRepository.forgetDetectedSender(sender)
                messagesFlow.emit("این شناسه از قبل روی «${account.bankName}» ثبت شده بود.")
                return@launch
            }
            try {
                saveAccount(account.copy(smsSenderIds = account.smsSenderIds + sender))
                preferencesRepository.forgetDetectedSender(sender)
                messagesFlow.emit("شناسه به «${account.bankName}» اضافه شد.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                messagesFlow.emit(error.message ?: "افزودن شناسه ناموفق بود.")
            }
        }
    }

    fun forgetSender(sender: String) {
        viewModelScope.launch { preferencesRepository.forgetDetectedSender(sender) }
    }

    fun syncHistoricalSms() {
        if (syncStateFlow.value.isSyncing) return
        viewModelScope.launch {
            syncStateFlow.value = SmsSyncUiState(isSyncing = true)
            try {
                val now = System.currentTimeMillis()
                val from = now - LOOKBACK_DAYS * 24L * 60L * 60L * 1000L
                // Network-stamped SMS can be a little ahead of the device clock.
                val summary = historicalSmsSync(from, now + SYNC_GRACE_MS)
                syncStateFlow.value = SmsSyncUiState(isSyncing = false, summary = summary)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                syncStateFlow.value = SmsSyncUiState(
                    isSyncing = false,
                    error = "همگام‌سازی ناموفق بود. دسترسی پیامک را بررسی کنید.",
                )
            }
        }
    }

    fun clearSyncResult() {
        if (!syncStateFlow.value.isSyncing) {
            syncStateFlow.value = SmsSyncUiState()
        }
    }

    private companion object {
        const val LOOKBACK_DAYS = 365L
        const val SYNC_GRACE_MS = 5L * 60L * 1000L
    }
}
