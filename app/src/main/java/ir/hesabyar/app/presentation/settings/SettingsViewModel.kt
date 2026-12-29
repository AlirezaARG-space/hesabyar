package ir.hesabyar.app.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.data.backup.BackupJson
import ir.hesabyar.app.data.update.AppUpdateChecker
import ir.hesabyar.app.domain.export.CsvExporter
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.BackupRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.domain.security.LockSecretHasher
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.domain.update.UpdateUiState
import ir.hesabyar.app.domain.usecase.HistoricalSmsSyncUseCase
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.PersianDigits
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

data class SmsSyncUiState(
    val isSyncing: Boolean = false,
    val summary: SmsSyncSummary? = null,
    val error: String? = null
)

data class BackupUiState(val isWorking: Boolean = false, val isError: Boolean = false, val message: String? = null)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    smsInboxRepository: SmsInboxRepository,
    reconciliationRepository: ReconciliationRepository,
    private val historicalSmsSync: HistoricalSmsSyncUseCase,
    private val accountRepository: AccountRepository,
    private val saveAccount: SaveAccountUseCase,
    private val backupRepository: BackupRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: ir.hesabyar.app.domain.repository.CategoryRepository,
    private val appUpdateChecker: AppUpdateChecker
) : ViewModel() {

    val categories: StateFlow<List<ir.hesabyar.app.domain.model.Category>> =
        categoryRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val archivedCategories: StateFlow<List<ir.hesabyar.app.domain.model.Category>> =
        categoryRepository.observeArchived()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val updateState: StateFlow<UpdateUiState> = appUpdateChecker.state

    /** Manual check from the Settings «بررسی به‌روزرسانی» button. */
    fun checkForUpdates() {
        viewModelScope.launch {
            appUpdateChecker.check(BuildConfig.VERSION_NAME)
        }
    }

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit

    val appLockEnabled: StateFlow<Boolean> = preferencesRepository.appLockEnabled

    val appPasswordConfigured: StateFlow<Boolean> = preferencesRepository.appPasswordConfigured

    val biometricUnlockEnabled: StateFlow<Boolean> = preferencesRepository.biometricUnlockEnabled

    val patternUnlockEnabled: StateFlow<Boolean> = preferencesRepository.patternUnlockEnabled

    val privacyMode: StateFlow<Boolean> = preferencesRepository.privacyMode

    val themeMode = preferencesRepository.themeMode
    val themePalette = preferencesRepository.themePalette
    val iconStyle = preferencesRepository.iconStyle
    val fontScale = preferencesRepository.fontScale
    val fontFamily = preferencesRepository.fontFamily

    val incomeType: StateFlow<IncomeType?> = preferencesRepository.incomeType

    val monthlyIncomeRials: StateFlow<Long> = preferencesRepository.monthlyIncomeRials

    val transactionAlertsEnabled: StateFlow<Boolean> = preferencesRepository.transactionAlertsEnabled

    val budgetNotificationsEnabled: StateFlow<Boolean> = preferencesRepository.budgetNotificationsEnabled

    val debtNotificationsEnabled: StateFlow<Boolean> = preferencesRepository.debtNotificationsEnabled

    val debugLogsEnabled: StateFlow<Boolean> = preferencesRepository.debugLogsEnabled

    fun setTransactionAlertsEnabled(enabled: Boolean) {
        preferencesRepository.setTransactionAlertsEnabled(enabled)
    }

    fun setBudgetNotificationsEnabled(enabled: Boolean) {
        preferencesRepository.setBudgetNotificationsEnabled(enabled)
    }

    fun setDebtNotificationsEnabled(enabled: Boolean) {
        preferencesRepository.setDebtNotificationsEnabled(enabled)
    }

    fun setDebugLogsEnabled(enabled: Boolean) {
        preferencesRepository.setDebugLogsEnabled(enabled)
        ir.hesabyar.app.data.debug.AppLogStore.info(
            "Settings",
            if (enabled) "Debug log overlay enabled" else "Debug log overlay disabled"
        )
    }

    /** Saves the employment/income style used to suggest a جاری overdraft ceiling. */
    fun setIncomeProfile(type: IncomeType?, monthlyIncomeRials: Long) {
        preferencesRepository.setIncomeProfile(type, monthlyIncomeRials.coerceAtLeast(0L))
    }

    /** Senders of bank-like messages that no account claims yet. */
    val detectedSenders = preferencesRepository.detectedSenders

    val accounts: StateFlow<List<Account>> = accountRepository.observeAccounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val messagesFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = messagesFlow.asSharedFlow()

    val pendingReviewCount: StateFlow<Int> = combine(
        smsInboxRepository.observeCount(),
        reconciliationRepository.observePendingCount()
    ) { inbox, reconciliations -> inbox + reconciliations }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    private val syncStateFlow = MutableStateFlow(SmsSyncUiState())
    val syncState: StateFlow<SmsSyncUiState> = syncStateFlow.asStateFlow()

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    fun setAppLockEnabled(enabled: Boolean) {
        preferencesRepository.setAppLockEnabled(enabled)
    }

    /** Enables the lock with the mandatory password and optional shortcuts. */
    fun enableAppLock(password: String, biometric: Boolean, pattern: List<Int>?) {
        preferencesRepository.setAppLockPassword(LockSecretHasher.create(password))
        preferencesRepository.setAppLockPattern(
            pattern?.let { LockSecretHasher.createPattern(it) }
        )
        preferencesRepository.setBiometricUnlockEnabled(biometric)
        preferencesRepository.setAppLockEnabled(true)
    }

    fun verifyAppPassword(password: String): Boolean = preferencesRepository.verifyAppLockPassword(password)

    fun disableAppLock() {
        preferencesRepository.clearAppLockCredentials()
    }

    fun changeAppPassword(password: String) {
        preferencesRepository.setAppLockPassword(LockSecretHasher.create(password))
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        preferencesRepository.setBiometricUnlockEnabled(enabled)
    }

    fun setPatternUnlockEnabled(enabled: Boolean, pattern: List<Int>? = null) {
        preferencesRepository.setAppLockPattern(
            if (enabled && pattern != null) LockSecretHasher.createPattern(pattern) else null
        )
    }

    fun setPrivacyMode(enabled: Boolean) {
        preferencesRepository.setPrivacyMode(enabled)
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    fun setThemePalette(palette: ir.hesabyar.app.util.AppThemePalette) {
        preferencesRepository.setThemePalette(palette)
    }

    fun setIconStyle(style: ir.hesabyar.app.util.AppIconStyle) {
        preferencesRepository.setIconStyle(style)
    }

    fun setFontScale(scale: ir.hesabyar.app.util.AppFontScale) {
        preferencesRepository.setFontScale(scale)
    }

    fun setFontFamily(family: ir.hesabyar.app.util.AppFontFamily) {
        preferencesRepository.setFontFamily(family)
    }

    fun addCategory(name: String, type: ir.hesabyar.app.domain.model.TransactionType) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            categoryRepository.insert(
                ir.hesabyar.app.domain.model.Category(
                    name = trimmed,
                    iconName = if (type ==
                        ir.hesabyar.app.domain.model.TransactionType.INCOME
                    ) {
                        "work"
                    } else {
                        "shopping_bag"
                    },
                    type = type
                )
            )
        }
    }

    fun archiveCategory(id: Long) {
        viewModelScope.launch {
            categoryRepository.archive(id)
        }
    }

    fun restoreCategory(id: Long) {
        viewModelScope.launch {
            categoryRepository.restore(id)
        }
    }

    val autoBackupEnabled: StateFlow<Boolean> = preferencesRepository.autoBackupEnabled
    val autoBackupStatus: StateFlow<String?> = preferencesRepository.autoBackupStatus

    fun setAutoBackupEnabled(enabled: Boolean) {
        preferencesRepository.setAutoBackupEnabled(enabled)
        if (enabled) {
            preferencesRepository.setAutoBackupStatus("پشتیبان‌گیری خودکار فعال شد؛ اولین آرشیو در حال ساخت است…")
            ir.hesabyar.app.data.backup.AutoBackupScheduler.enable(context)
        } else {
            ir.hesabyar.app.data.backup.AutoBackupScheduler.disable(context)
        }
    }

    /** Writes a JSON snapshot of all financial tables through the SAF stream. */
    fun exportBackup(uri: Uri) {
        runBackupTask {
            val snapshot = backupRepository.export()
            writeText(uri, BackupJson.encode(snapshot))
            val count = snapshot.accounts.size + snapshot.categories.size +
                snapshot.transactions.size + snapshot.savingsGoals.size +
                snapshot.accountBudgets.size + snapshot.bucketEntries.size + snapshot.debts.size
            BackupUiState(
                message = "پشتیبان دیتا با ${PersianDigits.toPersian(count)} رکورد ذخیره شد."
            )
        }
    }

    /** Writes a lossless `.zip` archive of all receipt images across all months through SAF. */
    fun exportReceiptsBackup(uri: Uri) {
        runBackupTask {
            val snapshot = backupRepository.export()
            val count = ir.hesabyar.app.data.backup.AutoBackupArchive.exportAllReceiptsToUri(
                context = context,
                snapshot = snapshot,
                targetUri = uri
            )
            BackupUiState(
                message = "پشتیبان عکس رسیدها با ${PersianDigits.toPersian(count)} تصویر ذخیره شد."
            )
        }
    }

    /** Writes a combined lossless `.zip` archive containing all database tables and receipt photos. */
    fun exportFullBackup(uri: Uri) {
        runBackupTask {
            val snapshot = backupRepository.export()
            val (records, photos) = ir.hesabyar.app.data.backup.AutoBackupArchive.exportFullBackupToUri(
                context = context,
                snapshot = snapshot,
                targetUri = uri
            )
            BackupUiState(
                message = "پشتیبان کامل ذخیره شد: ${PersianDigits.toPersian(records)} رکورد و " +
                    "${PersianDigits.toPersian(photos)} عکس"
            )
        }
    }

    private val _pendingRestore = MutableStateFlow<Pair<Uri, Boolean>?>(null)
    val pendingRestore: StateFlow<Pair<Uri, Boolean>?> = _pendingRestore.asStateFlow()

    fun onRestoreFileSelected(uri: Uri) {
        viewModelScope.launch {
            val isZip = ir.hesabyar.app.data.backup.AutoBackupArchive.isZipUri(context, uri)
            _pendingRestore.value = uri to isZip
        }
    }

    fun dismissPendingRestore() {
        _pendingRestore.value = null
    }

    /** Replaces local data with the selected `.json` or compressed `.zip` backup (including private receipts). */
    fun restoreBackup(uri: Uri) {
        _pendingRestore.value = null
        runBackupTask {
            val data = ir.hesabyar.app.data.backup.AutoBackupArchive.restoreFromUri(context, uri)
            val summary = backupRepository.restore(data)
            val skipped = if (summary.skippedTransactions > 0) {
                " (${PersianDigits.toPersian(summary.skippedTransactions)} تراکنش ناسازگار نادیده گرفته شد)"
            } else {
                ""
            }
            BackupUiState(
                message = "بازیابی کامل شد: ${PersianDigits.toPersian(summary.total)} رکورد$skipped"
            )
        }
    }

    /** Extracts only receipt photos from an older monthly `.zip` archive onto matching existing transactions. */
    fun restoreReceiptsOnly(uri: Uri) {
        _pendingRestore.value = null
        runBackupTask {
            val existing = transactionRepository.getAll()
            val summary = ir.hesabyar.app.data.backup.AutoBackupArchive.restoreReceiptsOnlyFromUri(
                context = context,
                uri = uri,
                existingTransactions = existing,
                onAttach = { txId, attachmentUri ->
                    transactionRepository.setAttachmentUri(txId, attachmentUri)
                }
            )
            val skipped = if (summary.skipped > 0) {
                " (${PersianDigits.toPersian(summary.skipped)} مورد بدون تراکنش منطبق رد شد)"
            } else {
                ""
            }
            BackupUiState(
                message = "بازیابی عکس رسیدها انجام شد: ${PersianDigits.toPersian(summary.restored)} تصویر$skipped"
            )
        }
    }

    fun exportCsv(uri: Uri) {
        runBackupTask {
            val transactions = transactionRepository.getAllDetailed()
            writeText(uri, CsvExporter.build(transactions))
            BackupUiState(
                message = "${PersianDigits.toPersian(transactions.size)} تراکنش به CSV خروجی داده شد."
            )
        }
    }

    fun clearBackupState() {
        if (!_backupState.value.isWorking) {
            _backupState.value = BackupUiState()
        }
    }

    private fun runBackupTask(block: suspend () -> BackupUiState) {
        if (_backupState.value.isWorking) return
        viewModelScope.launch {
            _backupState.value = BackupUiState(isWorking = true)
            try {
                _backupState.value = block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _backupState.value = BackupUiState(
                    isError = true,
                    message = error.message ?: "عملیات فایل ناموفق بود."
                )
            }
        }
    }

    private suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("نوشتن فایل ممکن نشد.")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private suspend fun readText(uri: Uri): String = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: throw IOException("خواندن فایل ممکن نشد.")
        if (text.length > MAX_BACKUP_CHARS) {
            throw IOException("فایل پشتیبان بیش از حد بزرگ است.")
        }
        text
    }

    fun setAmountUnit(unit: AmountUnit) {
        preferencesRepository.setAmountUnit(unit)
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
                // Imports every message the device ever received from a registered sender.
                val summary = historicalSmsSync()
                syncStateFlow.value = SmsSyncUiState(isSyncing = false, summary = summary)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                syncStateFlow.value = SmsSyncUiState(
                    isSyncing = false,
                    error = "همگام‌سازی ناموفق بود. دسترسی پیامک را بررسی کنید."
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
        const val MAX_BACKUP_CHARS = 20_000_000
    }
}
