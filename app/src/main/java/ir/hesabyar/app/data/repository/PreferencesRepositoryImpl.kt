package ir.hesabyar.app.data.repository

import android.content.SharedPreferences
import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.security.LockSecret
import ir.hesabyar.app.domain.security.LockSecretHasher
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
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

    private val sendersMutex = Mutex()
    private val _detectedSenders = MutableStateFlow(readDetectedSenders())
    override val detectedSenders: StateFlow<List<DetectedSender>> = _detectedSenders.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_APP_LOCK_ENABLED, false),
    )
    override val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _appPasswordConfigured = MutableStateFlow(
        readLockSecret(KEY_PASSWORD_PREFIX) != null,
    )
    override val appPasswordConfigured: StateFlow<Boolean> = _appPasswordConfigured.asStateFlow()

    private val _biometricUnlockEnabled = MutableStateFlow(
        _appPasswordConfigured.value && preferences.getBoolean(KEY_BIOMETRIC_UNLOCK, false),
    )
    override val biometricUnlockEnabled: StateFlow<Boolean> = _biometricUnlockEnabled.asStateFlow()

    private val _patternUnlockEnabled = MutableStateFlow(
        _appPasswordConfigured.value && readLockSecret(KEY_PATTERN_PREFIX) != null,
    )
    override val patternUnlockEnabled: StateFlow<Boolean> = _patternUnlockEnabled.asStateFlow()

    private val _privacyMode = MutableStateFlow(preferences.getBoolean(KEY_PRIVACY_MODE, false))
    override val privacyMode: StateFlow<Boolean> = _privacyMode.asStateFlow()

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromStored(preferences.getString(KEY_THEME_MODE, null)),
    )
    override val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _themePalette = MutableStateFlow(
        ir.hesabyar.app.util.AppThemePalette.fromStored(preferences.getString(KEY_THEME_PALETTE, null)),
    )
    override val themePalette: StateFlow<ir.hesabyar.app.util.AppThemePalette> = _themePalette.asStateFlow()

    private val _iconStyle = MutableStateFlow(
        ir.hesabyar.app.util.AppIconStyle.fromStored(preferences.getString(KEY_ICON_STYLE, null)),
    )
    override val iconStyle: StateFlow<ir.hesabyar.app.util.AppIconStyle> = _iconStyle.asStateFlow()

    private val _fontScale = MutableStateFlow(
        ir.hesabyar.app.util.AppFontScale.fromStored(preferences.getString(KEY_FONT_SCALE, null)),
    )
    override val fontScale: StateFlow<ir.hesabyar.app.util.AppFontScale> = _fontScale.asStateFlow()

    private val _fontFamily = MutableStateFlow(
        ir.hesabyar.app.util.AppFontFamily.fromStored(preferences.getString(KEY_FONT_FAMILY, null)),
    )
    override val fontFamily: StateFlow<ir.hesabyar.app.util.AppFontFamily> = _fontFamily.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_AUTO_BACKUP_ENABLED, false),
    )
    override val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _autoBackupStatus = MutableStateFlow(
        preferences.getString(KEY_AUTO_BACKUP_STATUS, null),
    )
    override val autoBackupStatus: StateFlow<String?> = _autoBackupStatus.asStateFlow()

    private val _userName = MutableStateFlow(preferences.getString(KEY_USER_NAME, null).orEmpty())
    override val userName: StateFlow<String> = _userName.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(
        preferences.getBoolean(KEY_ONBOARDING_COMPLETED, false),
    )
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _budgetReminderNotifiedMonth = MutableStateFlow(
        preferences.getString(KEY_BUDGET_REMINDER_MONTH, null),
    )
    override val budgetReminderNotifiedMonth: StateFlow<String?> =
        _budgetReminderNotifiedMonth.asStateFlow()

    private val _budgetThresholdNotifiedKeys = MutableStateFlow(
        // SharedPreferences hands back a live set; copy it so callers only see immutable snapshots.
        preferences.getStringSet(KEY_BUDGET_THRESHOLD_KEYS, null)?.toSet().orEmpty(),
    )
    override val budgetThresholdNotifiedKeys: StateFlow<Set<String>> =
        _budgetThresholdNotifiedKeys.asStateFlow()

    private val _debtReminderNotifiedKeys = MutableStateFlow(
        preferences.getStringSet(KEY_DEBT_REMINDER_KEYS, null)?.toSet().orEmpty(),
    )
    override val debtReminderNotifiedKeys: StateFlow<Set<String>> =
        _debtReminderNotifiedKeys.asStateFlow()

    private val _insightStartMonth = MutableStateFlow(
        preferences.getString(KEY_INSIGHT_START_MONTH, null),
    )
    override val insightStartMonth: StateFlow<String?> = _insightStartMonth.asStateFlow()

    private val _incomeType = MutableStateFlow(
        preferences.getString(KEY_INCOME_TYPE, null)?.let { stored ->
            runCatching { IncomeType.valueOf(stored) }.getOrNull()
        },
    )
    override val incomeType: StateFlow<IncomeType?> = _incomeType.asStateFlow()

    private val _monthlyIncomeRials = MutableStateFlow(
        preferences.getLong(KEY_MONTHLY_INCOME_RIALS, 0L),
    )
    override val monthlyIncomeRials: StateFlow<Long> = _monthlyIncomeRials.asStateFlow()

    private val _transactionAlertsEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_TRANSACTION_ALERTS_ENABLED, true),
    )
    override val transactionAlertsEnabled: StateFlow<Boolean> =
        _transactionAlertsEnabled.asStateFlow()

    private val _budgetNotificationsEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_BUDGET_NOTIFICATIONS_ENABLED, true),
    )
    override val budgetNotificationsEnabled: StateFlow<Boolean> =
        _budgetNotificationsEnabled.asStateFlow()

    private val _debtNotificationsEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_DEBT_NOTIFICATIONS_ENABLED, true),
    )
    override val debtNotificationsEnabled: StateFlow<Boolean> =
        _debtNotificationsEnabled.asStateFlow()

    private val _debugLogsEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_DEBUG_LOGS_ENABLED, false),
    )
    override val debugLogsEnabled: StateFlow<Boolean> = _debugLogsEnabled.asStateFlow()

    override fun setDebugLogsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_DEBUG_LOGS_ENABLED, enabled).apply()
        _debugLogsEnabled.value = enabled
    }

    override fun setTransactionAlertsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_TRANSACTION_ALERTS_ENABLED, enabled).apply()
        _transactionAlertsEnabled.value = enabled
    }

    override fun setBudgetNotificationsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_BUDGET_NOTIFICATIONS_ENABLED, enabled).apply()
        _budgetNotificationsEnabled.value = enabled
    }

    override fun setDebtNotificationsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_DEBT_NOTIFICATIONS_ENABLED, enabled).apply()
        _debtNotificationsEnabled.value = enabled
    }

    override fun setIncomeProfile(type: IncomeType?, monthlyIncomeRials: Long) {
        val safeIncome = monthlyIncomeRials.coerceAtLeast(0L)
        preferences.edit().apply {
            if (type == null) remove(KEY_INCOME_TYPE) else putString(KEY_INCOME_TYPE, type.name)
            putLong(KEY_MONTHLY_INCOME_RIALS, safeIncome)
        }.apply()
        _incomeType.value = type
        _monthlyIncomeRials.value = safeIncome
    }

    override fun setAmountUnit(unit: AmountUnit) {
        preferences.edit().putString(KEY_AMOUNT_UNIT, unit.name).apply()
        _amountUnit.value = unit
    }

    override fun setAppLockEnabled(enabled: Boolean) {
        // A lock without a password could never be unlocked; require the password first.
        val value = enabled && _appPasswordConfigured.value
        preferences.edit().putBoolean(KEY_APP_LOCK_ENABLED, value).apply()
        _appLockEnabled.value = value
    }

    override fun setAppLockPassword(secret: LockSecret) {
        persistLockSecret(KEY_PASSWORD_PREFIX, secret)
        _appPasswordConfigured.value = true
    }

    override fun verifyAppLockPassword(password: String): Boolean {
        val stored = readLockSecret(KEY_PASSWORD_PREFIX) ?: return false
        return LockSecretHasher.verify(password, stored)
    }

    override fun setAppLockPattern(secret: LockSecret?) {
        if (secret == null) {
            clearLockSecret(KEY_PATTERN_PREFIX)
        } else {
            persistLockSecret(KEY_PATTERN_PREFIX, secret)
        }
        _patternUnlockEnabled.value = _appPasswordConfigured.value &&
            readLockSecret(KEY_PATTERN_PREFIX) != null
    }

    override fun verifyAppLockPattern(pattern: List<Int>): Boolean {
        val stored = readLockSecret(KEY_PATTERN_PREFIX) ?: return false
        return LockSecretHasher.verifyPattern(pattern, stored)
    }

    override fun setBiometricUnlockEnabled(enabled: Boolean) {
        val value = enabled && _appPasswordConfigured.value
        preferences.edit().putBoolean(KEY_BIOMETRIC_UNLOCK, value).apply()
        _biometricUnlockEnabled.value = value
    }

    override fun clearAppLockCredentials() {
        preferences.edit()
            .putBoolean(KEY_APP_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_UNLOCK, false)
            .apply()
        clearLockSecret(KEY_PASSWORD_PREFIX)
        clearLockSecret(KEY_PATTERN_PREFIX)
        _appPasswordConfigured.value = false
        _biometricUnlockEnabled.value = false
        _patternUnlockEnabled.value = false
        _appLockEnabled.value = false
    }

    override fun setPrivacyMode(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
        _privacyMode.value = enabled
    }

    override fun setThemeMode(mode: AppThemeMode) {
        preferences.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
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

    override fun setBudgetReminderNotifiedMonth(monthKey: String?) {
        if (monthKey == null) {
            preferences.edit().remove(KEY_BUDGET_REMINDER_MONTH).apply()
        } else {
            preferences.edit().putString(KEY_BUDGET_REMINDER_MONTH, monthKey).apply()
        }
        _budgetReminderNotifiedMonth.value = monthKey
    }

    override fun addBudgetThresholdNotifiedKeys(keys: Set<String>) {
        if (keys.isEmpty()) return
        val merged = _budgetThresholdNotifiedKeys.value + keys
        preferences.edit().putStringSet(KEY_BUDGET_THRESHOLD_KEYS, merged).apply()
        _budgetThresholdNotifiedKeys.value = merged
    }

    override fun addDebtReminderNotifiedKeys(keys: Set<String>) {
        if (keys.isEmpty()) return
        val merged = _debtReminderNotifiedKeys.value + keys
        preferences.edit().putStringSet(KEY_DEBT_REMINDER_KEYS, merged).apply()
        _debtReminderNotifiedKeys.value = merged
    }

    override fun setInsightStartMonth(monthKey: String?) {
        if (monthKey == null) {
            preferences.edit().remove(KEY_INSIGHT_START_MONTH).apply()
        } else {
            preferences.edit().putString(KEY_INSIGHT_START_MONTH, monthKey).apply()
        }
        _insightStartMonth.value = monthKey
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

    private fun persistLockSecret(prefix: String, secret: LockSecret) {
        preferences.edit()
            .putString("${prefix}_salt", secret.saltBase64)
            .putString("${prefix}_hash", secret.hashBase64)
            .putInt("${prefix}_iterations", secret.iterations)
            .apply()
    }

    private fun readLockSecret(prefix: String): LockSecret? {
        val salt = preferences.getString("${prefix}_salt", null) ?: return null
        val hash = preferences.getString("${prefix}_hash", null) ?: return null
        val iterations = preferences.getInt("${prefix}_iterations", 0)
        if (iterations <= 0) return null
        return LockSecret(saltBase64 = salt, hashBase64 = hash, iterations = iterations)
    }

    private fun clearLockSecret(prefix: String) {
        preferences.edit()
            .remove("${prefix}_salt")
            .remove("${prefix}_hash")
            .remove("${prefix}_iterations")
            .apply()
    }

    private fun readAmountUnit(): AmountUnit {
        val stored = preferences.getString(KEY_AMOUNT_UNIT, null) ?: return AmountUnit.TOMAN
        return runCatching { AmountUnit.valueOf(stored) }.getOrDefault(AmountUnit.TOMAN)
    }

    override fun setThemePalette(palette: ir.hesabyar.app.util.AppThemePalette) {
        _themePalette.value = palette
        preferences.edit().putString(KEY_THEME_PALETTE, palette.name).apply()
    }

    override fun setIconStyle(style: ir.hesabyar.app.util.AppIconStyle) {
        _iconStyle.value = style
        preferences.edit().putString(KEY_ICON_STYLE, style.name).apply()
    }

    override fun setFontScale(scale: ir.hesabyar.app.util.AppFontScale) {
        _fontScale.value = scale
        preferences.edit().putString(KEY_FONT_SCALE, scale.name).apply()
    }

    override fun setFontFamily(family: ir.hesabyar.app.util.AppFontFamily) {
        _fontFamily.value = family
        preferences.edit().putString(KEY_FONT_FAMILY, family.name).apply()
    }

    override fun setAutoBackupEnabled(enabled: Boolean) {
        _autoBackupEnabled.value = enabled
        preferences.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
    }

    override fun setAutoBackupStatus(status: String?) {
        _autoBackupStatus.value = status
        preferences.edit().apply {
            if (status == null) remove(KEY_AUTO_BACKUP_STATUS) else putString(KEY_AUTO_BACKUP_STATUS, status)
        }.apply()
    }

    private companion object {
        const val KEY_AMOUNT_UNIT = "amount_unit"
        const val KEY_DETECTED_SENDERS = "detected_sms_senders"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        const val KEY_PASSWORD_PREFIX = "app_lock_password"
        const val KEY_PATTERN_PREFIX = "app_lock_pattern"
        const val KEY_BIOMETRIC_UNLOCK = "app_lock_biometric"
        const val KEY_PRIVACY_MODE = "privacy_mode"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_THEME_PALETTE = "theme_palette"
        const val KEY_ICON_STYLE = "icon_style"
        const val KEY_FONT_SCALE = "font_scale"
        const val KEY_FONT_FAMILY = "font_family"
        const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        const val KEY_AUTO_BACKUP_STATUS = "auto_backup_status"
        const val KEY_USER_NAME = "user_name"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_BUDGET_REMINDER_MONTH = "budget_reminder_notified_month"
        const val KEY_BUDGET_THRESHOLD_KEYS = "budget_threshold_notified_keys"
        const val KEY_DEBT_REMINDER_KEYS = "debt_reminder_notified_keys"
        const val KEY_INSIGHT_START_MONTH = "insight_start_month"
        const val KEY_INCOME_TYPE = "income_type"
        const val KEY_MONTHLY_INCOME_RIALS = "monthly_income_rials"
        const val KEY_TRANSACTION_ALERTS_ENABLED = "transaction_alerts_enabled"
        const val KEY_BUDGET_NOTIFICATIONS_ENABLED = "budget_notifications_enabled"
        const val KEY_DEBT_NOTIFICATIONS_ENABLED = "debt_notifications_enabled"
        const val KEY_DEBUG_LOGS_ENABLED = "debug_logs_enabled"
        const val MAX_DETECTED_SENDERS = 25
        const val MAX_NAME_LENGTH = 40
    }
}
