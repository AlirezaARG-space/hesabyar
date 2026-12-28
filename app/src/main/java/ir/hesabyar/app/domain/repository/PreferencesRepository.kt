package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.security.LockSecret
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Local, on-device user preferences. Nothing here leaves the device.
 */
interface PreferencesRepository {

    /** Rials are always the storage unit; this only changes display/input. */
    val amountUnit: StateFlow<AmountUnit>

    /**
     * Senders of bank-like messages that no account claims yet. Only the sender address and
     * the bank name parsed from the body are kept — never the message text.
     */
    val detectedSenders: StateFlow<List<DetectedSender>>

    /** Optional app lock. The in-app password is the primary method; see below. */
    val appLockEnabled: StateFlow<Boolean>

    /** True once an app password hash exists, so the lock can actually be unlocked. */
    val appPasswordConfigured: StateFlow<Boolean>

    /** Fingerprint/face shortcut offered on the lock screen, in addition to the password. */
    val biometricUnlockEnabled: StateFlow<Boolean>

    /** In-app 3x3 pattern shortcut offered on the lock screen, in addition to the password. */
    val patternUnlockEnabled: StateFlow<Boolean>

    /** Masks every amount on display (forms stay editable). Default off. */
    val privacyMode: StateFlow<Boolean>

    /** Light, dark or follow the device. Default: follow the device. */
    val themeMode: StateFlow<AppThemeMode>

    /** Name entered during onboarding; shown on the dashboard greeting. */
    val userName: StateFlow<String>

    /** True once the welcome flow finished on this install. */
    val onboardingCompleted: StateFlow<Boolean>

    /**
     * Key of the upcoming month ("1405-10") for which the end-of-month reminder was already
     * posted. Keeps the reminder to once per month even though the worker runs daily.
     */
    val budgetReminderNotifiedMonth: StateFlow<String?>

    /**
     * Keys ("1405-9:3:80") of monthly budget thresholds (80% / 100%) already announced on this
     * device. Kept per account, month and threshold so each alert is posted once across restarts.
     */
    val budgetThresholdNotifiedKeys: StateFlow<Set<String>>

    /**
     * Keys ("<debtId>:<dueTimestamp>") of debt due-date reminders already posted on this device.
     * Keeping the due timestamp means editing a debt's due date schedules a fresh reminder.
     */
    val debtReminderNotifiedKeys: StateFlow<Set<String>>

    /**
     * First Jalali month ("1405-09") the 50/30/20 insight may show, captured on this install's
     * first launch. The insight can move forward from here but never before it.
     */
    val insightStartMonth: StateFlow<String?>

    /** Employment/income style chosen at onboarding or in Settings; null until set. */
    val incomeType: StateFlow<IncomeType?>

    /** Fixed monthly salary (employee) or average monthly income (freelancer), in Rials. */
    val monthlyIncomeRials: StateFlow<Long>

    /** Local alert prompting a category after a new SMS transaction is recorded. */
    val transactionAlertsEnabled: StateFlow<Boolean>

    /** End-of-month budget reminder and 80% / 100% budget threshold alerts. */
    val budgetNotificationsEnabled: StateFlow<Boolean>

    /** Debt due-date reminders. */
    val debtNotificationsEnabled: StateFlow<Boolean>

    /** Shows a floating in-app log viewer button for troubleshooting. Default off. */
    val debugLogsEnabled: StateFlow<Boolean>

    /** Curated brand color palette. Default: TEAL. */
    val themePalette: StateFlow<ir.hesabyar.app.util.AppThemePalette>

    /** Curated icon tile shape style. Default: ROUNDED. */
    val iconStyle: StateFlow<ir.hesabyar.app.util.AppIconStyle>

    /** Curated typography scale. Default: NORMAL. */
    val fontScale: StateFlow<ir.hesabyar.app.util.AppFontScale>

    /** Curated font family. Default: VAZIRMATN. */
    val fontFamily: StateFlow<ir.hesabyar.app.util.AppFontFamily>

    /** Whether automatic 4-day monthly compressed backups are enabled. Default off. */
    val autoBackupEnabled: StateFlow<Boolean>

    /** Short Persian status summary of the latest automatic backup run. */
    val autoBackupStatus: StateFlow<String?>

    fun setTransactionAlertsEnabled(enabled: Boolean)

    fun setBudgetNotificationsEnabled(enabled: Boolean)

    fun setDebtNotificationsEnabled(enabled: Boolean)

    fun setDebugLogsEnabled(enabled: Boolean)

    fun setAutoBackupEnabled(enabled: Boolean)

    fun setAutoBackupStatus(status: String?)

    fun setThemePalette(palette: ir.hesabyar.app.util.AppThemePalette)

    fun setIconStyle(style: ir.hesabyar.app.util.AppIconStyle)

    fun setFontScale(scale: ir.hesabyar.app.util.AppFontScale)

    fun setFontFamily(family: ir.hesabyar.app.util.AppFontFamily)

    fun setIncomeProfile(type: IncomeType?, monthlyIncomeRials: Long)

    fun setAmountUnit(unit: AmountUnit)

    fun setAppLockEnabled(enabled: Boolean)

    /** Stores a salted hash of the mandatory app password. */
    fun setAppLockPassword(secret: LockSecret)

    fun verifyAppLockPassword(password: String): Boolean

    /** Stores or clears the optional pattern shortcut. */
    fun setAppLockPattern(secret: LockSecret?)

    fun verifyAppLockPattern(pattern: List<Int>): Boolean

    fun setBiometricUnlockEnabled(enabled: Boolean)

    /** Removes the password, pattern and shortcut flags when the lock is turned off. */
    fun clearAppLockCredentials()

    fun setPrivacyMode(enabled: Boolean)

    fun setThemeMode(mode: AppThemeMode)

    fun setUserName(name: String)

    fun setOnboardingCompleted(completed: Boolean)

    fun setBudgetReminderNotifiedMonth(monthKey: String?)

    /** Adds threshold keys to the notified set; existing keys are kept. */
    fun addBudgetThresholdNotifiedKeys(keys: Set<String>)

    /** Adds debt due-date reminder keys to the notified set; existing keys are kept. */
    fun addDebtReminderNotifiedKeys(keys: Set<String>)

    /** Stores the first month the 50/30/20 insight may show; null clears it. */
    fun setInsightStartMonth(monthKey: String?)

    /** Records (or bumps) a sender that no account matched. */
    suspend fun rememberDetectedSender(sender: String, bankName: String?)

    /** Removes a sender from the suggestion list, e.g. after it was added to an account. */
    suspend fun forgetDetectedSender(sender: String)

    suspend fun clearDetectedSenders()
}
