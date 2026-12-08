package ir.hesabyar.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.usecase.HistoricalSmsSyncUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
) : ViewModel() {

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit

    val autoApplySmsBalance: StateFlow<Boolean> = preferencesRepository.autoApplySmsBalance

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

    fun syncHistoricalSms() {
        if (syncStateFlow.value.isSyncing) return
        viewModelScope.launch {
            syncStateFlow.value = SmsSyncUiState(isSyncing = true)
            try {
                val now = System.currentTimeMillis()
                val from = now - LOOKBACK_DAYS * 24L * 60L * 60L * 1000L
                val summary = historicalSmsSync(from, now)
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
    }
}
