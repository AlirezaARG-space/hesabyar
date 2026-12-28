package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.security.LockSecret
import ir.hesabyar.app.domain.security.LockSecretHasher
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePreferencesRepository(
    initialUnit: AmountUnit = AmountUnit.TOMAN,
    initialName: String = "",
    onboardingDone: Boolean = false,
    lockEnabled: Boolean = false,
    privacyOn: Boolean = false,
    initialThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    initialInsightStartMonth: String? = null,
    initialBudgetThresholdKeys: Set<String> = emptySet(),
    initialDebtReminderKeys: Set<String> = emptySet(),
    initialIncomeType: IncomeType? = null,
    initialMonthlyIncomeRials: Long = 0L,
    initialTransactionAlertsEnabled: Boolean = true,
    initialBudgetNotificationsEnabled: Boolean = true,
    initialDebtNotificationsEnabled: Boolean = true,
) : PreferencesRepository {

    private val _amountUnit = MutableStateFlow(initialUnit)
    override val amountUnit: StateFlow<AmountUnit> = _amountUnit.asStateFlow()

    private val _detectedSenders = MutableStateFlow<List<DetectedSender>>(emptyList())
    override val detectedSenders: StateFlow<List<DetectedSender>> = _detectedSenders.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(lockEnabled)
    override val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private var passwordSecret: LockSecret? = null
    private var patternSecret: LockSecret? = null

    private val _appPasswordConfigured = MutableStateFlow(false)
    override val appPasswordConfigured: StateFlow<Boolean> = _appPasswordConfigured.asStateFlow()

    private val _biometricUnlockEnabled = MutableStateFlow(false)
    override val biometricUnlockEnabled: StateFlow<Boolean> = _biometricUnlockEnabled.asStateFlow()

    private val _patternUnlockEnabled = MutableStateFlow(false)
    override val patternUnlockEnabled: StateFlow<Boolean> = _patternUnlockEnabled.asStateFlow()

    private val _privacyMode = MutableStateFlow(privacyOn)
    override val privacyMode: StateFlow<Boolean> = _privacyMode.asStateFlow()

    private val _themeMode = MutableStateFlow(initialThemeMode)
    override val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _userName = MutableStateFlow(initialName)
    override val userName: StateFlow<String> = _userName.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(onboardingDone)
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _budgetReminderNotifiedMonth = MutableStateFlow<String?>(null)
    override val budgetReminderNotifiedMonth: StateFlow<String?> =
        _budgetReminderNotifiedMonth.asStateFlow()

    private val _budgetThresholdNotifiedKeys = MutableStateFlow(initialBudgetThresholdKeys)
    override val budgetThresholdNotifiedKeys: StateFlow<Set<String>> =
        _budgetThresholdNotifiedKeys.asStateFlow()

    private val _debtReminderNotifiedKeys = MutableStateFlow(initialDebtReminderKeys)
    override val debtReminderNotifiedKeys: StateFlow<Set<String>> =
        _debtReminderNotifiedKeys.asStateFlow()

    private val _insightStartMonth = MutableStateFlow(initialInsightStartMonth)
    override val insightStartMonth: StateFlow<String?> = _insightStartMonth.asStateFlow()

    private val _incomeType = MutableStateFlow(initialIncomeType)
    override val incomeType: StateFlow<IncomeType?> = _incomeType.asStateFlow()

    private val _monthlyIncomeRials = MutableStateFlow(initialMonthlyIncomeRials)
    override val monthlyIncomeRials: StateFlow<Long> = _monthlyIncomeRials.asStateFlow()

    private val _transactionAlertsEnabled = MutableStateFlow(initialTransactionAlertsEnabled)
    override val transactionAlertsEnabled: StateFlow<Boolean> = _transactionAlertsEnabled.asStateFlow()

    private val _budgetNotificationsEnabled = MutableStateFlow(initialBudgetNotificationsEnabled)
    override val budgetNotificationsEnabled: StateFlow<Boolean> = _budgetNotificationsEnabled.asStateFlow()

    private val _debtNotificationsEnabled = MutableStateFlow(initialDebtNotificationsEnabled)
    override val debtNotificationsEnabled: StateFlow<Boolean> = _debtNotificationsEnabled.asStateFlow()

    private val _debugLogsEnabled = MutableStateFlow(false)
    override val debugLogsEnabled: StateFlow<Boolean> = _debugLogsEnabled.asStateFlow()

    private val _themePalette = MutableStateFlow(ir.hesabyar.app.util.AppThemePalette.TEAL)
    override val themePalette: StateFlow<ir.hesabyar.app.util.AppThemePalette> = _themePalette.asStateFlow()

    private val _iconStyle = MutableStateFlow(ir.hesabyar.app.util.AppIconStyle.ROUNDED)
    override val iconStyle: StateFlow<ir.hesabyar.app.util.AppIconStyle> = _iconStyle.asStateFlow()

    private val _fontScale = MutableStateFlow(ir.hesabyar.app.util.AppFontScale.NORMAL)
    override val fontScale: StateFlow<ir.hesabyar.app.util.AppFontScale> = _fontScale.asStateFlow()

    private val _fontFamily = MutableStateFlow(ir.hesabyar.app.util.AppFontFamily.VAZIRMATN)
    override val fontFamily: StateFlow<ir.hesabyar.app.util.AppFontFamily> = _fontFamily.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(false)
    override val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _autoBackupStatus = MutableStateFlow<String?>(null)
    override val autoBackupStatus: StateFlow<String?> = _autoBackupStatus.asStateFlow()

    override fun setAutoBackupEnabled(enabled: Boolean) {
        _autoBackupEnabled.value = enabled
    }

    override fun setAutoBackupStatus(status: String?) {
        _autoBackupStatus.value = status
    }

    override fun setTransactionAlertsEnabled(enabled: Boolean) {
        _transactionAlertsEnabled.value = enabled
    }

    override fun setBudgetNotificationsEnabled(enabled: Boolean) {
        _budgetNotificationsEnabled.value = enabled
    }

    override fun setDebtNotificationsEnabled(enabled: Boolean) {
        _debtNotificationsEnabled.value = enabled
    }

    override fun setDebugLogsEnabled(enabled: Boolean) {
        _debugLogsEnabled.value = enabled
    }

    override fun setThemePalette(palette: ir.hesabyar.app.util.AppThemePalette) {
        _themePalette.value = palette
    }

    override fun setIconStyle(style: ir.hesabyar.app.util.AppIconStyle) {
        _iconStyle.value = style
    }

    override fun setFontScale(scale: ir.hesabyar.app.util.AppFontScale) {
        _fontScale.value = scale
    }

    override fun setFontFamily(family: ir.hesabyar.app.util.AppFontFamily) {
        _fontFamily.value = family
    }

    override fun setIncomeProfile(type: IncomeType?, monthlyIncomeRials: Long) {
        _incomeType.value = type
        _monthlyIncomeRials.value = monthlyIncomeRials.coerceAtLeast(0L)
    }

    override fun setAmountUnit(unit: AmountUnit) {
        _amountUnit.value = unit
    }

    override fun setAppLockEnabled(enabled: Boolean) {
        _appLockEnabled.value = enabled && _appPasswordConfigured.value
    }

    override fun setAppLockPassword(secret: LockSecret) {
        passwordSecret = secret
        _appPasswordConfigured.value = true
    }

    override fun verifyAppLockPassword(password: String): Boolean =
        passwordSecret?.let { LockSecretHasher.verify(password, it) } == true

    override fun setAppLockPattern(secret: LockSecret?) {
        patternSecret = secret
        _patternUnlockEnabled.value = secret != null && _appPasswordConfigured.value
    }

    override fun verifyAppLockPattern(pattern: List<Int>): Boolean =
        patternSecret?.let { LockSecretHasher.verifyPattern(pattern, it) } == true

    override fun setBiometricUnlockEnabled(enabled: Boolean) {
        _biometricUnlockEnabled.value = enabled && _appPasswordConfigured.value
    }

    override fun clearAppLockCredentials() {
        passwordSecret = null
        patternSecret = null
        _appLockEnabled.value = false
        _appPasswordConfigured.value = false
        _biometricUnlockEnabled.value = false
        _patternUnlockEnabled.value = false
    }

    override fun setPrivacyMode(enabled: Boolean) {
        _privacyMode.value = enabled
    }

    override fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
    }

    override fun setUserName(name: String) {
        _userName.value = name.trim()
    }

    override fun setOnboardingCompleted(completed: Boolean) {
        _onboardingCompleted.value = completed
    }

    override fun setBudgetReminderNotifiedMonth(monthKey: String?) {
        _budgetReminderNotifiedMonth.value = monthKey
    }

    override fun addBudgetThresholdNotifiedKeys(keys: Set<String>) {
        _budgetThresholdNotifiedKeys.value = _budgetThresholdNotifiedKeys.value + keys
    }

    override fun addDebtReminderNotifiedKeys(keys: Set<String>) {
        _debtReminderNotifiedKeys.value = _debtReminderNotifiedKeys.value + keys
    }

    override fun setInsightStartMonth(monthKey: String?) {
        _insightStartMonth.value = monthKey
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
