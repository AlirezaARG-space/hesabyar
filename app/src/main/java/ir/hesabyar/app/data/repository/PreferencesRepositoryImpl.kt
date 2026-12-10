package ir.hesabyar.app.data.repository

import android.content.SharedPreferences
import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val preferences: SharedPreferences,
) : PreferencesRepository {

    private val _amountUnit = MutableStateFlow(readAmountUnit())
    override val amountUnit: StateFlow<AmountUnit> = _amountUnit.asStateFlow()

    private val _autoApplySmsBalance = MutableStateFlow(
        preferences.getBoolean(KEY_AUTO_APPLY_SMS_BALANCE, true),
    )
    override val autoApplySmsBalance: StateFlow<Boolean> = _autoApplySmsBalance.asStateFlow()

    private val sendersMutex = Mutex()
    private val _detectedSenders = MutableStateFlow(readDetectedSenders())
    override val detectedSenders: StateFlow<List<DetectedSender>> = _detectedSenders.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_APP_LOCK_ENABLED, false),
    )
    override val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _privacyMode = MutableStateFlow(preferences.getBoolean(KEY_PRIVACY_MODE, false))
    override val privacyMode: StateFlow<Boolean> = _privacyMode.asStateFlow()

    private val _userName = MutableStateFlow(preferences.getString(KEY_USER_NAME, null).orEmpty())
    override val userName: StateFlow<String> = _userName.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(
        preferences.getBoolean(KEY_ONBOARDING_COMPLETED, false),
    )
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    override fun setAmountUnit(unit: AmountUnit) {
        preferences.edit().putString(KEY_AMOUNT_UNIT, unit.name).apply()
        _amountUnit.value = unit
    }

    override fun setAutoApplySmsBalance(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_APPLY_SMS_BALANCE, enabled).apply()
        _autoApplySmsBalance.value = enabled
    }

    override fun setAppLockEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
        _appLockEnabled.value = enabled
    }

    override fun setPrivacyMode(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
        _privacyMode.value = enabled
    }

    override fun setUserName(name: String) {
        val trimmed = name.trim().take(MAX_NAME_LENGTH)
        preferences.edit().putString(KEY_USER_NAME, trimmed).apply()
        _userName.value = trimmed
    }

    override fun setOnboardingCompleted(completed: Boolean) {
        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
        _onboardingCompleted.value = completed
    }

    override suspend fun rememberDetectedSender(sender: String, bankName: String?) {
        val normalized = SmsSenderIds.normalize(sender) ?: return
        sendersMutex.withLock {
            val current = _detectedSenders.value
            val now = System.currentTimeMillis()
            val existing = current.firstOrNull { SmsSenderIds.matches(it.sender, normalized) }
            val updated = if (existing != null) {
                current.map { item ->
                    if (item === existing) {
                        item.copy(
                            messageCount = item.messageCount + 1,
                            lastSeenAt = now,
                            bankName = bankName ?: item.bankName,
                        )
                    } else {
                        item
                    }
                }
            } else {
                listOf(DetectedSender(normalized, bankName, 1, now)) + current
            }.sortedByDescending { it.lastSeenAt }
                .take(MAX_DETECTED_SENDERS)
            persist(updated)
        }
    }

    override suspend fun forgetDetectedSender(sender: String) {
        sendersMutex.withLock {
            persist(_detectedSenders.value.filterNot { SmsSenderIds.matches(it.sender, sender) })
        }
    }

    override suspend fun clearDetectedSenders() {
        sendersMutex.withLock { persist(emptyList()) }
    }

    private fun persist(senders: List<DetectedSender>) {
        val text = senders.joinToString("\n") { item ->
            listOf(
                item.sender.replace('|', ' '),
                item.bankName.orEmpty().replace('|', ' '),
                item.messageCount.toString(),
                item.lastSeenAt.toString(),
            ).joinToString("|")
        }
        preferences.edit().putString(KEY_DETECTED_SENDERS, text).apply()
        _detectedSenders.value = senders
    }

    private fun readDetectedSenders(): List<DetectedSender> {
        val raw = preferences.getString(KEY_DETECTED_SENDERS, null) ?: return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 4) return@mapNotNull null
            val sender = SmsSenderIds.normalize(parts[0]) ?: return@mapNotNull null
            DetectedSender(
                sender = sender,
                bankName = parts[1].ifBlank { null },
                messageCount = parts[2].toIntOrNull() ?: 1,
                lastSeenAt = parts[3].toLongOrNull() ?: 0L,
            )
        }.sortedByDescending { it.lastSeenAt }.take(MAX_DETECTED_SENDERS)
    }

    private fun readAmountUnit(): AmountUnit {
        val stored = preferences.getString(KEY_AMOUNT_UNIT, null) ?: return AmountUnit.TOMAN
        return runCatching { AmountUnit.valueOf(stored) }.getOrDefault(AmountUnit.TOMAN)
    }

    private companion object {
        const val KEY_AMOUNT_UNIT = "amount_unit"
        const val KEY_AUTO_APPLY_SMS_BALANCE = "auto_apply_sms_balance"
        const val KEY_DETECTED_SENDERS = "detected_sms_senders"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        const val KEY_PRIVACY_MODE = "privacy_mode"
        const val KEY_USER_NAME = "user_name"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val MAX_DETECTED_SENDERS = 25
        const val MAX_NAME_LENGTH = 40
    }
}
