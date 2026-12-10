package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePreferencesRepository(
    initialUnit: AmountUnit = AmountUnit.TOMAN,
    autoApply: Boolean = true,
    initialName: String = "",
    onboardingDone: Boolean = false,
    lockEnabled: Boolean = false,
    privacyOn: Boolean = false,
) : PreferencesRepository {

    private val _amountUnit = MutableStateFlow(initialUnit)
    override val amountUnit: StateFlow<AmountUnit> = _amountUnit.asStateFlow()

    private val _autoApplySmsBalance = MutableStateFlow(autoApply)
    override val autoApplySmsBalance: StateFlow<Boolean> = _autoApplySmsBalance.asStateFlow()

    private val _detectedSenders = MutableStateFlow<List<DetectedSender>>(emptyList())
    override val detectedSenders: StateFlow<List<DetectedSender>> = _detectedSenders.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(lockEnabled)
    override val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _privacyMode = MutableStateFlow(privacyOn)
    override val privacyMode: StateFlow<Boolean> = _privacyMode.asStateFlow()

    private val _userName = MutableStateFlow(initialName)
    override val userName: StateFlow<String> = _userName.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(onboardingDone)
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    override fun setAmountUnit(unit: AmountUnit) {
        _amountUnit.value = unit
    }

    override fun setAutoApplySmsBalance(enabled: Boolean) {
        _autoApplySmsBalance.value = enabled
    }

    override fun setAppLockEnabled(enabled: Boolean) {
        _appLockEnabled.value = enabled
    }

    override fun setPrivacyMode(enabled: Boolean) {
        _privacyMode.value = enabled
    }

    override fun setUserName(name: String) {
        _userName.value = name.trim()
    }

    override fun setOnboardingCompleted(completed: Boolean) {
        _onboardingCompleted.value = completed
    }

    override suspend fun rememberDetectedSender(sender: String, bankName: String?) {
        val current = _detectedSenders.value
        val existing = current.firstOrNull { it.sender == sender }
        _detectedSenders.value = if (existing == null) {
            current + DetectedSender(sender, bankName, 1, System.currentTimeMillis())
        } else {
            current.map {
                if (it.sender == sender) {
                    it.copy(messageCount = it.messageCount + 1, bankName = bankName ?: it.bankName)
                } else {
                    it
                }
            }
        }
    }

    override suspend fun forgetDetectedSender(sender: String) {
        _detectedSenders.value = _detectedSenders.value.filterNot { it.sender == sender }
    }

    override suspend fun clearDetectedSenders() {
        _detectedSenders.value = emptyList()
    }
}
