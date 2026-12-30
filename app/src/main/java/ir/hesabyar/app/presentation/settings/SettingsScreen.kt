package ir.hesabyar.app.presentation.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.data.backup.AutoBackupArchive
import ir.hesabyar.app.data.backup.AutoBackupRequirements
import ir.hesabyar.app.data.notification.AppNotifications
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.sms.BankSmsSenders
import ir.hesabyar.app.domain.update.UpdateStatus
import ir.hesabyar.app.domain.update.UpdateUiState
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.components.icon
import ir.hesabyar.app.presentation.components.toPersianSummary
import ir.hesabyar.app.presentation.security.AppLockSetupDialog
import ir.hesabyar.app.presentation.security.BiometricAuthenticator
import ir.hesabyar.app.presentation.security.NewPasswordDialog
import ir.hesabyar.app.presentation.security.PasswordPromptDialog
import ir.hesabyar.app.presentation.security.PatternSetupDialog
import ir.hesabyar.app.presentation.security.findFragmentActivity
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation
import ir.hesabyar.app.util.UiMoney
import ir.hesabyar.app.util.hasSmsPermissions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onNavigateToSmsReview: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val amountUnit by viewModel.amountUnit.collectAsStateWithLifecycle()
    val pendingReviewCount by viewModel.pendingReviewCount.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val detectedSenders by viewModel.detectedSenders.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
    val appPasswordConfigured by viewModel.appPasswordConfigured.collectAsStateWithLifecycle()
    val biometricUnlockEnabled by viewModel.biometricUnlockEnabled.collectAsStateWithLifecycle()
    val patternUnlockEnabled by viewModel.patternUnlockEnabled.collectAsStateWithLifecycle()
    val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themePalette by viewModel.themePalette.collectAsStateWithLifecycle()
    val iconStyle by viewModel.iconStyle.collectAsStateWithLifecycle()
    val fontScale by viewModel.fontScale.collectAsStateWithLifecycle()
    val fontFamily by viewModel.fontFamily.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val archivedCategories by viewModel.archivedCategories.collectAsStateWithLifecycle()
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showAutoBackupSetupDialog by rememberSaveable { mutableStateOf(false) }
    val incomeType by viewModel.incomeType.collectAsStateWithLifecycle()
    val monthlyIncomeRials by viewModel.monthlyIncomeRials.collectAsStateWithLifecycle()
    val transactionAlertsEnabled by viewModel.transactionAlertsEnabled.collectAsStateWithLifecycle()
    val budgetNotificationsEnabled by viewModel.budgetNotificationsEnabled.collectAsStateWithLifecycle()
    val debtNotificationsEnabled by viewModel.debtNotificationsEnabled.collectAsStateWithLifecycle()
    val debugLogsEnabled by viewModel.debugLogsEnabled.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsStateWithLifecycle()
    val autoBackupStatus by viewModel.autoBackupStatus.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var senderToAttach by remember { mutableStateOf<String?>(null) }
    var showLockSetup by remember { mutableStateOf(false) }
    var showDisableLock by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showNewPassword by remember { mutableStateOf(false) }
    var showPatternSetup by remember { mutableStateOf(false) }
    var showRecoveredPassword by remember { mutableStateOf(false) }
    var showIncomeDialog by remember { mutableStateOf(false) }
    // Which accordion section is open; null means all sections are collapsed.
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    LaunchedEffect(backupState.message) {
        val message = backupState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearBackupState()
    }

    val context = LocalContext.current
    val biometricAvailable = remember(context) {
        BiometricAuthenticator.isBiometricAvailable(context)
    }
    val deviceSecure = remember(context) { BiometricAuthenticator.isDeviceSecure(context) }
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportBackup) }
    val createReceiptsBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> uri?.let(viewModel::exportReceiptsBackup) }
    val createFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> uri?.let(viewModel::exportFullBackup) }
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::onRestoreFileSelected) }
    val openReceiptsRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::restoreReceiptsOnly) }
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(viewModel::exportCsv) }
    val autoBackupPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setAutoBackupEnabled(true)
        }
    }
    var hasSmsPermission by remember { mutableStateOf(context.hasSmsPermissions()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasSmsPermission = context.hasSmsPermissions()
    }
    var notificationsEnabled by remember { mutableStateOf(AppNotifications.areEnabled(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = AppNotifications.areEnabled(context)
        // If the prompt was dismissed/denied, send the user to the system page so they can
        // still switch notifications on without hunting through settings.
        if (!granted) AppNotifications.openSettings(context)
    }

    LifecycleResumeEffect(Unit) {
        notificationsEnabled = AppNotifications.areEnabled(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        hasSmsPermission = context.hasSmsPermissions()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "تنظیمات",
                icon = Icons.Outlined.Settings,
                iconAccent = AppAccents.Slate
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrivacyHeroCard(
                subtitle = "همهٔ داده‌ها فقط روی همین دستگاه ذخیره می‌شوند. " +
                    "اتصال‌های شبکه فقط دریافت قیمت لحظه‌ای ارز از نوبیتکس و بررسی " +
                    "به‌روزرسانی از صفحهٔ انتشار عمومی GitHub است؛ هیچ حساب، تحلیل‌گر " +
                    "یا همگام‌سازی ابری وجود ندارد."
            )

            val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Security: lock, password, biometrics, privacy mode.
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Security,
                        accent = AppAccents.Blue,
                        title = "امنیت",
                        subtitle = "قفل برنامه، رمز و حریم خصوصی",
                        expanded = expandedSection == "security",
                        onClick = {
                            expandedSection = if (expandedSection == "security") null else "security"
                        }
                    )
                    if (expandedSection == "security") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            SecurityCard(
                                appLockEnabled = appLockEnabled,
                                appPasswordConfigured = appPasswordConfigured,
                                biometricUnlockEnabled = biometricUnlockEnabled,
                                patternUnlockEnabled = patternUnlockEnabled,
                                biometricAvailable = biometricAvailable,
                                privacyMode = privacyMode,
                                onLockChange = { enabled ->
                                    if (enabled) showLockSetup = true else showDisableLock = true
                                },
                                onBiometricChange = viewModel::setBiometricUnlockEnabled,
                                onPatternChange = { enabled ->
                                    if (enabled) {
                                        showPatternSetup = true
                                    } else {
                                        viewModel.setPatternUnlockEnabled(false)
                                    }
                                },
                                onChangePassword = { showChangePassword = true },
                                onPrivacyChange = viewModel::setPrivacyMode,
                                embedded = true
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 2. Bank SMS automation + detected senders.
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Sms,
                        accent = AppAccents.Teal,
                        title = "پیامک‌های بانکی",
                        subtitle = if (hasSmsPermission) {
                            "فعال • همگام‌سازی و فرستنده‌ها"
                        } else {
                            "نیاز به اجازه • همگام‌سازی"
                        },
                        expanded = expandedSection == "sms",
                        onClick = {
                            expandedSection = if (expandedSection == "sms") null else "sms"
                        }
                    )
                    if (expandedSection == "sms") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            SmsAutomationCard(
                                hasPermission = hasSmsPermission,
                                pendingReviewCount = pendingReviewCount,
                                syncState = syncState,
                                onRequestPermission = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.RECEIVE_SMS,
                                            Manifest.permission.READ_SMS
                                        )
                                    )
                                },
                                onOpenSettings = context::openAppSettings,
                                onSync = viewModel::syncHistoricalSms,
                                onReview = onNavigateToSmsReview,
                                embedded = true
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "شناسه‌های فرستندهٔ شناسایی‌شده",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            DetectedSendersCard(
                                senders = detectedSenders,
                                hasAccounts = accounts.isNotEmpty(),
                                onAdd = { senderToAttach = it },
                                onIgnore = viewModel::forgetSender,
                                embedded = true
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 3. Notifications: system permission plus every local alert category.
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Notifications,
                        accent = AppAccents.Sky,
                        title = "اعلان‌ها",
                        subtitle = if (notificationsEnabled) {
                            "فعال • تراکنش، بودجه و بدهی"
                        } else {
                            "خاموش • برای یادآوری‌ها فعال کنید"
                        },
                        expanded = expandedSection == "notifications",
                        onClick = {
                            expandedSection = if (expandedSection == "notifications") {
                                null
                            } else {
                                "notifications"
                            }
                        }
                    )
                    if (expandedSection == "notifications") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            NotificationsCard(
                                notificationsEnabled = notificationsEnabled,
                                onEnableNotifications = {
                                    if (AppNotifications.needsRuntimePermission(context)) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } else {
                                        AppNotifications.openSettings(context)
                                    }
                                },
                                transactionAlertsEnabled = transactionAlertsEnabled,
                                onTransactionAlertsChange = viewModel::setTransactionAlertsEnabled,
                                budgetNotificationsEnabled = budgetNotificationsEnabled,
                                onBudgetNotificationsChange = viewModel::setBudgetNotificationsEnabled,
                                debtNotificationsEnabled = debtNotificationsEnabled,
                                onDebtNotificationsChange = viewModel::setDebtNotificationsEnabled,
                                embedded = true
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 4. Backup and exports.
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Backup,
                        accent = AppAccents.Amber,
                        title = "پشتیبان‌گیری و خروجی",
                        subtitle = "پشتیبان JSON / ZIP خودکار و خروجی CSV",
                        expanded = expandedSection == "backup",
                        onClick = {
                            expandedSection = if (expandedSection == "backup") null else "backup"
                        }
                    )
                    if (expandedSection == "backup") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            BackupCard(
                                isWorking = backupState.isWorking,
                                autoBackupEnabled = autoBackupEnabled,
                                autoBackupStatus = autoBackupStatus,
                                onToggleAutoBackup = { enabled ->
                                    if (enabled) {
                                        showAutoBackupSetupDialog = true
                                    } else {
                                        viewModel.setAutoBackupEnabled(false)
                                    }
                                },
                                onCreateBackup = {
                                    val stamp = AutoBackupArchive.timestampStamp()
                                    createBackupLauncher.launch("hesabyar-data-$stamp.json")
                                },
                                onCreateReceiptsBackup = {
                                    val stamp = AutoBackupArchive.timestampStamp()
                                    createReceiptsBackupLauncher.launch("hesabyar-receipts-$stamp.zip")
                                },
                                onCreateFullBackup = {
                                    val stamp = AutoBackupArchive.timestampStamp()
                                    createFullBackupLauncher.launch("hesabyar-full-$stamp.zip")
                                },
                                onRestore = {
                                    openBackupLauncher.launch(
                                        arrayOf("application/json", "application/zip", "text/plain", "*/*")
                                    )
                                },
                                onRestoreReceipts = {
                                    openReceiptsRestoreLauncher.launch(
                                        arrayOf("application/zip", "*/*")
                                    )
                                },
                                onRestoreFull = {
                                    openBackupLauncher.launch(
                                        arrayOf("application/zip", "application/json", "*/*")
                                    )
                                },
                                onExportCsv = {
                                    val stamp = AutoBackupArchive.timestampStamp()
                                    createCsvLauncher.launch("hesabyar-transactions-$stamp.csv")
                                },
                                embedded = true
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 5. Income profile (overdraft ceiling suggestion).
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Work,
                        accent = AppAccents.Emerald,
                        title = "شغل و درآمد",
                        subtitle = if (incomeType == null || monthlyIncomeRials <= 0L) {
                            "پیشنهاد سقف اضافه برداشت"
                        } else {
                            "ثبت‌شده • پیشنهاد سقف"
                        },
                        expanded = expandedSection == "income",
                        onClick = {
                            expandedSection = if (expandedSection == "income") null else "income"
                        }
                    )
                    if (expandedSection == "income") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            IncomeProfileCard(
                                type = incomeType,
                                monthlyIncomeRials = monthlyIncomeRials,
                                unit = amountUnit,
                                onEdit = { showIncomeDialog = true },
                                embedded = true
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 6. Appearance and display unit.
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Palette,
                        accent = AppAccents.Violet,
                        title = "ظاهر و نمایش",
                        subtitle = "ظاهر برنامه و واحد مبالغ",
                        expanded = expandedSection == "appearance",
                        onClick = {
                            expandedSection = if (expandedSection == "appearance") null else "appearance"
                        }
                    )
                    if (expandedSection == "appearance") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            ThemeCard(
                                selected = themeMode,
                                onSelect = viewModel::setThemeMode,
                                embedded = true
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(10.dp))
                            ThemePaletteSelector(
                                selected = themePalette,
                                onSelect = viewModel::setThemePalette
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(10.dp))
                            IconStyleSelector(
                                selected = iconStyle,
                                onSelect = viewModel::setIconStyle
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(10.dp))
                            FontScaleSelector(
                                selected = fontScale,
                                onSelect = viewModel::setFontScale
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(10.dp))
                            FontFamilySelector(
                                selected = fontFamily,
                                onSelect = viewModel::setFontFamily
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(8.dp))
                            UnitCard(
                                selected = amountUnit,
                                onSelect = viewModel::setAmountUnit,
                                embedded = true
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // Always-visible top-level Category Manager modal row with distinct badge.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCategoriesDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مدیریت و افزودن دسته‌بندی‌ها",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${categories.size} دسته فعال • افزودن دسته جدید یا بایگانی",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "پنجره بازشو",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (showCategoriesDialog) {
                        ManageCategoriesDialog(
                            categories = categories,
                            archivedCategories = archivedCategories,
                            onAdd = viewModel::addCategory,
                            onArchive = viewModel::archiveCategory,
                            onRestore = viewModel::restoreCategory,
                            onDismiss = { showCategoriesDialog = false }
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // Debug / event logs floating button toggle.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setDebugLogsEnabled(!debugLogsEnabled) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BugReport,
                            contentDescription = null,
                            tint = AppAccents.Amber,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لاگ‌های برنامه (عیب‌یابی)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "نمایش دکمهٔ شناور رویدادها و اطلاعات فنی در بالای صفحه",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = debugLogsEnabled,
                            onCheckedChange = viewModel::setDebugLogsEnabled
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // 7. About and update check (kept at the bottom).
                    SettingsExpandableRow(
                        icon = Icons.Outlined.Info,
                        accent = AppAccents.Slate,
                        title = "درباره و به‌روزرسانی",
                        subtitle = "نسخه ${BuildConfig.VERSION_NAME} • بررسی به‌روزرسانی",
                        expanded = expandedSection == "about",
                        onClick = {
                            expandedSection = if (expandedSection == "about") null else "about"
                        }
                    )
                    if (expandedSection == "about") {
                        HorizontalDivider(color = dividerColor)
                        Column(
                            modifier = Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp
                            )
                        ) {
                            SettingsCard(
                                icon = Icons.Outlined.Info,
                                title = "درباره حساب‌یار",
                                subtitle =
                                    "نسخه ${BuildConfig.VERSION_NAME} — ساخته‌شده با Kotlin، Jetpack Compose و Room. " +
                                        "آفلاین به‌صورت پیش‌فرض؛ اتصال‌های شبکه فقط قیمت ارز از نوبیتکس " +
                                        "و بررسی به‌روزرسانی از GitHub است.",
                                accent = AppAccents.Slate,
                                embedded = true
                            )
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(Modifier.height(8.dp))
                            UpdateCard(
                                state = updateState,
                                onCheck = viewModel::checkForUpdates,
                                onOpenRelease = { url -> context.openReleasePage(url) },
                                embedded = true
                            )
                        }
                    }
                }
            }
        }
    }

    if (showIncomeDialog) {
        IncomeProfileDialog(
            initialType = incomeType,
            initialIncomeRials = monthlyIncomeRials,
            unit = amountUnit,
            onDismiss = { showIncomeDialog = false },
            onSave = { type, incomeRials ->
                viewModel.setIncomeProfile(type, incomeRials)
                showIncomeDialog = false
            }
        )
    }

    if (showLockSetup) {
        AppLockSetupDialog(
            title = "فعال‌سازی قفل برنامه",
            description = "رمز برنامه اجباری است و فقط به‌صورت هش ذخیره می‌شود. اثر انگشت و الگو " +
                "میانبرهای اختیاری هستند و رمز همیشه کار می‌کند.",
            submitLabel = "فعال‌سازی قفل",
            biometricAvailable = biometricAvailable,
            onDismiss = { showLockSetup = false },
            onSubmit = { password, biometric, pattern ->
                viewModel.enableAppLock(password, biometric, pattern)
                showLockSetup = false
            }
        )
    }

    if (showDisableLock) {
        PasswordPromptDialog(
            title = "خاموش کردن قفل",
            description = "برای غیرفعال کردن قفل، رمز برنامه را وارد کنید.",
            confirmLabel = "خاموش کن",
            onDismiss = { showDisableLock = false },
            onVerify = viewModel::verifyAppPassword,
            onSuccess = {
                viewModel.disableAppLock()
                showDisableLock = false
            },
            onForgot = if (deviceSecure) {
                {
                    showDisableLock = false
                    val activity = context.findFragmentActivity()
                    if (activity != null) {
                        BiometricAuthenticator.promptDeviceCredential(
                            activity = activity,
                            title = "بازیابی رمز حساب‌یار",
                            subtitle = "برای خاموش کردن قفل، هویت خود را با قفل دستگاه تأیید کنید.",
                            onSuccess = { viewModel.disableAppLock() },
                            onCancel = {},
                            onError = {}
                        )
                    }
                }
            } else {
                null
            }
        )
    }

    if (showChangePassword) {
        PasswordPromptDialog(
            title = "تغییر رمز برنامه",
            description = "ابتدا رمز فعلی را وارد کنید.",
            confirmLabel = "ادامه",
            onDismiss = { showChangePassword = false },
            onVerify = viewModel::verifyAppPassword,
            onSuccess = {
                showChangePassword = false
                showNewPassword = true
            },
            onForgot = if (deviceSecure) {
                {
                    showChangePassword = false
                    val activity = context.findFragmentActivity()
                    if (activity != null) {
                        BiometricAuthenticator.promptDeviceCredential(
                            activity = activity,
                            title = "بازیابی رمز حساب‌یار",
                            subtitle = "با قفل صفحهٔ دستگاه هویت خود را تأیید کنید.",
                            onSuccess = { showRecoveredPassword = true },
                            onCancel = {},
                            onError = {}
                        )
                    }
                }
            } else {
                null
            }
        )
    }

    if (showNewPassword) {
        NewPasswordDialog(
            onDismiss = { showNewPassword = false },
            onSubmit = { password ->
                viewModel.changeAppPassword(password)
                showNewPassword = false
            }
        )
    }

    if (showRecoveredPassword) {
        NewPasswordDialog(
            onDismiss = { showRecoveredPassword = false },
            onSubmit = { password ->
                viewModel.changeAppPassword(password)
                showRecoveredPassword = false
            }
        )
    }

    if (showPatternSetup) {
        PatternSetupDialog(
            onDismiss = { showPatternSetup = false },
            onSubmit = { pattern ->
                viewModel.setPatternUnlockEnabled(true, pattern)
                showPatternSetup = false
            }
        )
    }

    val pendingSender = senderToAttach
    if (pendingSender != null) {
        AlertDialog(
            modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
            onDismissRequest = { senderToAttach = null },
            title = { Text("افزودن شناسهٔ فرستنده") },
            text = {
                Column {
                    Text(
                        text = "شناسه «$pendingSender» به کدام حساب اضافه شود؟ " +
                            "پیامک‌های بعدی این حساب با همین شناسه ثبت می‌شوند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                    if (accounts.isEmpty()) {
                        Text(
                            text = "هنوز حسابی نساخته‌اید. ابتدا در بخش حساب‌ها یک حساب اضافه کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        accounts.forEach { account ->
                            TextButton(
                                onClick = {
                                    viewModel.addSenderToAccount(pendingSender, account.id)
                                    senderToAttach = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = account.cardLabel(),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = account.bankName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { senderToAttach = null }) { Text("انصراف") }
            }
        )
    }

    pendingRestore?.let { (uri, isZip) ->
        if (isZip) {
            AlertDialog(
                modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
                onDismissRequest = viewModel::dismissPendingRestore,
                title = { Text("انتخاب نوع بازیابی آرشیو ZIP") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "می‌خواهید کل دیتابیس را با این آرشیو جایگزین کنید، یا فقط عکس‌های رسید همین ماه را بدون دست زدن به اطلاعات فعلی اضافه کنید؟",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = { viewModel.restoreReceiptsOnly(uri) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("فقط بازیابی عکس‌های رسید")
                        }
                        OutlinedButton(
                            onClick = { viewModel.restoreBackup(uri) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("بازیابی کامل (جایگزینی کل دیتابیس)")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = viewModel::dismissPendingRestore) { Text("انصراف") }
                }
            )
        } else {
            AlertDialog(
                modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
                onDismissRequest = viewModel::dismissPendingRestore,
                title = { Text("بازیابی پشتیبان JSON") },
                text = {
                    Text(
                        "همهٔ حساب‌ها، تراکنش‌ها، دسته‌بندی‌ها، قلک‌ها، بودجه‌ها و بدهی‌ها با محتوای " +
                            "فایل انتخابی جایگزین می‌شوند. این کار قابل بازگشت نیست؛ ابتدا از " +
                            "داده‌های فعلی پشتیبان بگیرید."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.restoreBackup(uri) }) {
                        Text("بازیابی کامل")
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissPendingRestore) { Text("انصراف") }
                }
            )
        }
    }

    if (showAutoBackupSetupDialog) {
        AutoBackupRequirementsDialog(
            onDismiss = { showAutoBackupSetupDialog = false },
            onConfirmEnable = {
                showAutoBackupSetupDialog = false
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    autoBackupPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    viewModel.setAutoBackupEnabled(true)
                }
            }
        )
    }
}

@Composable
private fun AutoBackupRequirementsDialog(onDismiss: () -> Unit, onConfirmEnable: () -> Unit) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(AutoBackupRequirements.Status()) }
    var xiaomiAutostartConfirmed by rememberSaveable { mutableStateOf(false) }
    var disclaimerAccepted by rememberSaveable { mutableStateOf(false) }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        AutoBackupRequirements.readStatus(context) { status = it }
    }

    LaunchedEffect(context) {
        AutoBackupRequirements.readStatus(context) { status = it }
    }
    LifecycleResumeEffect(context) {
        AutoBackupRequirements.readStatus(context) { status = it }
        onPauseOrDispose { }
    }

    val canEnable = status.canEnable(
        xiaomiAutostartConfirmed = xiaomiAutostartConfirmed,
        disclaimerAccepted = disclaimerAccepted
    )

    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "پیش‌نیازهای پشتیبان‌گیری خودکار",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "این تنظیمات فقط برای فعال‌سازی پشتیبان‌گیری خودکار لازم هستند " +
                        "و هیچ تأثیری روی سایر بخش‌های برنامه ندارند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 1. Unused app hibernation / auto-revoke (verified via official AndroidX API).
                RequirementChecklistItem(
                    title = "خاموش کردن توقف فعالیت در زمان عدم استفاده",
                    subtitle = if (status.unusedRestrictionsSupported) {
                        "در صفحه اطلاعات برنامه گزینه «Pause app activity if unused» را خاموش کنید " +
                            "تا پس از چند ماه بی‌استفاده‌ای، سیستم کارهای پس‌زمینه را متوقف نکند."
                    } else {
                        "این محدودیت روی نسخه فعلی اندروید گوشی شما پشتیبانی نمی‌شود."
                    },
                    satisfied = status.unusedRestrictionsDisabled,
                    actionLabel = if (status.unusedRestrictionsSupported && !status.unusedRestrictionsDisabled) {
                        "باز کردن تنظیمات"
                    } else {
                        null
                    },
                    onAction = {
                        runCatching {
                            settingsLauncher.launch(AutoBackupRequirements.unusedAppRestrictionsIntent(context))
                        }.onFailure {
                            AutoBackupRequirements.openIntentSafely(
                                context,
                                AutoBackupRequirements.appDetailsIntent(context)
                            )
                        }
                    }
                )

                // 2. Battery optimization exemption (verified via PowerManager).
                RequirementChecklistItem(
                    title = "معافیت بهینه‌سازی باتری",
                    subtitle = if (status.isXiaomiFamily) {
                        "در تنظیمات باتری، حالت بدون محدودیت («Don't optimize» / «No restrictions») " +
                            "را برای حساب‌یار انتخاب کنید."
                    } else {
                        "برای جلوگیری از توقف در حالت صرفه‌جویی باتری، بهینه‌سازی باتری را برای " +
                            "حساب‌یار خاموش (Unrestricted) کنید."
                    },
                    satisfied = status.ignoringBatteryOptimizations,
                    actionLabel = if (!status.ignoringBatteryOptimizations) "تنظیمات باتری" else null,
                    onAction = {
                        runCatching {
                            settingsLauncher.launch(AutoBackupRequirements.batteryOptimizationListIntent())
                        }.onFailure {
                            AutoBackupRequirements.openIntentSafely(
                                context,
                                AutoBackupRequirements.appDetailsIntent(context)
                            )
                        }
                    },
                    secondaryActionLabel = if (status.isXiaomiFamily) "اطلاعات برنامه (No restrictions)" else null,
                    onSecondaryAction = if (status.isXiaomiFamily) {
                        {
                            AutoBackupRequirements.openIntentSafely(
                                context,
                                AutoBackupRequirements.appDetailsIntent(context)
                            )
                        }
                    } else {
                        null
                    }
                )

                // 3. OEM autostart (best-effort launch + manual confirmation).
                if (status.isXiaomiFamily) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (xiaomiAutostartConfirmed) {
                                AppAccents.Emerald.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (xiaomiAutostartConfirmed) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.WarningAmber
                                    },
                                    contentDescription = null,
                                    tint = if (xiaomiAutostartConfirmed) AppAccents.Emerald else AppAccents.Amber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "شروع خودکار پس‌زمینه (Autostart)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "اندروید اجازه خواندن خودکار این گزینه را نمی‌دهد. " +
                                    "وارد صفحه Autostart شوید و حساب‌یار را روشن کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { AutoBackupRequirements.openXiaomiAutostartSettings(context) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("باز کردن تنظیمات Autostart")
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { xiaomiAutostartConfirmed = !xiaomiAutostartConfirmed },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = xiaomiAutostartConfirmed,
                                    onCheckedChange = { xiaomiAutostartConfirmed = it }
                                )
                                Text(
                                    text = "گزینه Background autostart را روشن کردم",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Mandatory disclaimer box + acceptance checkbox.
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = AppAccents.Amber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AppAccents.Amber.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = AppAccents.Amber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "سلب مسئولیت محدودیت‌های سیستم‌عامل",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "به دلیل محدودیت‌های سیستم‌عامل و مدیریت باتری سازنده گوشی، " +
                                "بستن اجباری برنامه (Force stop)، " +
                                "برنامه‌های پاک‌ساز/بهینه‌ساز، تغییر تنظیمات توسط سیستم‌عامل یا " +
                                "باز نکردن طولانی‌مدت برنامه ممکن است باعث تأخیر یا اجرا نشدن " +
                                "پشتیبان‌گیری خودکار شود. حساب‌یار تضمینی برای اجرای ۱۰۰٪ در زمان دقیق " +
                                "ندارد و مسئولیتی در قبال اجرا نشدن پشتیبان خودکار ندارد؛ " +
                                "پشتیبان‌گیری دستی همیشه در دسترس است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { disclaimerAccepted = !disclaimerAccepted },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = disclaimerAccepted,
                                onCheckedChange = { disclaimerAccepted = it }
                            )
                            Text(
                                text = "محدودیت‌ها و سلب مسئولیت را خواندم و می‌پذیرم",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmEnable,
                enabled = canEnable
            ) {
                Text("فعال‌سازی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun RequirementChecklistItem(
    title: String,
    subtitle: String,
    satisfied: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (satisfied) AppAccents.Emerald.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (satisfied) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (satisfied) AppAccents.Emerald else AppAccents.Amber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null) {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(actionLabel)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                TextButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(secondaryActionLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun DetectedSendersCard(
    senders: List<DetectedSender>,
    hasAccounts: Boolean,
    onAdd: (String) -> Unit,
    onIgnore: (String) -> Unit,
    embedded: Boolean = false
) {
    val visibleSenders = senders.filter { sender ->
        BankSmsSenders.hasEnoughBankMessages(sender.messageCount)
    }
    SettingsBlock(embedded = embedded) {
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Sms,
                    accent = AppAccents.Cyan,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "شناسه‌های فرستندهٔ شناسایی‌شده",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "پیامک‌های بانکی از این شماره‌ها آمده اما به هیچ حسابی وصل نیستند؛ " +
                            "فقط فرستنده‌های با دست‌کم ۳ پیامک نمایش داده می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
        if (embedded) {
            Text(
                text = "پیامک‌های بانکی از این شماره‌ها آمده اما به هیچ حسابی وصل نیستند؛ " +
                    "فقط فرستنده‌های با دست‌کم ۳ پیامک نمایش داده می‌شوند.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
        if (visibleSenders.isEmpty()) {
            Text(
                text = "فعلاً فرستندهٔ جدیدی با دست‌کم ۳ پیامک بانکی پیدا نشده است. اگر پیامک بانکی " +
                    "ثبت نشد، شناسهٔ فرستنده را در فرم همان حساب وارد کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            visibleSenders.forEach { sender ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sender.sender,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = buildString {
                                sender.bankName?.let { append(it).append(" · ") }
                                append(
                                    "${PersianDigits.toPersian(sender.messageCount)} پیامک"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { onAdd(sender.sender) },
                        enabled = hasAccounts
                    ) { Text("افزودن به حساب") }
                    IconButton(onClick = { onIgnore(sender.sender) }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "نادیده گرفتن",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmsAutomationCard(
    hasPermission: Boolean,
    pendingReviewCount: Int,
    syncState: SmsSyncUiState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onSync: () -> Unit,
    onReview: () -> Unit,
    embedded: Boolean = false
) {
    SettingsBlock(embedded = embedded) {
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Sms,
                    accent = AppAccents.Teal,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پیامک‌های بانکی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (hasPermission) {
                            "فعال است؛ تراکنش‌های بانکی خودکار ثبت می‌شوند."
                        } else {
                            "برای ثبت خودکار، اجازه پیامک لازم است."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
        if (embedded) {
            Text(
                text = if (hasPermission) {
                    "پیامک‌های بانکی فعال است؛ تراکنش‌های بانکی خودکار ثبت می‌شوند."
                } else {
                    "برای ثبت خودکار، اجازه پیامک لازم است."
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (hasPermission) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = if (hasPermission) {
                "فقط پیامک‌هایی ثبت می‌شوند که شناسهٔ فرستنده‌شان روی یک حساب ثبت شده باشد؛ در نتیجه پیامک اپراتور یا رسیدهای شخصی وارد نمی‌شوند."
            } else {
                "برای ثبت خودکار، شناسهٔ فرستندهٔ بانک را در فرم حساب وارد کنید. رد کردن اجازه، ثبت دستی را محدود نمی‌کند."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = "موجودی هر حساب همیشه از آخرین «ماندهٔ» گزارش‌شده در پیامک همان حساب تنظیم " +
                "می‌شود؛ حتی اگر منفی باشد (با ثبت سابقه).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))
        if (!hasPermission) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequestPermission) {
                    Text("فعال‌سازی دسترسی")
                }
                OutlinedButton(onClick = onOpenSettings) {
                    Text("تنظیمات برنامه")
                }
            }
        } else {
            Button(
                onClick = onSync,
                enabled = !syncState.isSyncing
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("همگام‌سازی پیامک‌های قبلی")
            }

            if (syncState.isSyncing) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "در حال بررسی پیامک‌های بانکی…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            syncState.summary?.let { summary ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = summary.toPersianSummary(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            syncState.error?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onReview) {
                Text(
                    if (pendingReviewCount > 0) {
                        "بررسی پیامک‌ها (${PersianDigits.toPersian(pendingReviewCount)})"
                    } else {
                        "بررسی پیامک‌ها"
                    }
                )
            }
        }
    }
}

@Composable
private fun UpdateCard(
    state: UpdateUiState,
    onCheck: () -> Unit,
    onOpenRelease: (String) -> Unit,
    embedded: Boolean = false
) {
    val currentVersion = state.currentVersionName.ifBlank { BuildConfig.VERSION_NAME }
    val checking = state.status == UpdateStatus.CHECKING
    val releaseUrl = state.releaseUrl?.takeIf { it.startsWith("https://") }
    SettingsBlock(embedded = embedded) {
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.SystemUpdate,
                    accent = AppAccents.Blue,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "به‌روزرسانی برنامه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "نسخهٔ فعلی: $currentVersion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        } else {
            Text(
                text = "نسخهٔ فعلی: $currentVersion",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
        when (state.status) {
            UpdateStatus.IDLE -> Text(
                text = "هر بار که برنامه را باز کنید به‌طور خودکار بررسی می‌شود؛ می‌توانید همین حالا هم بررسی کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            UpdateStatus.CHECKING -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "در حال بررسی نسخهٔ جدید…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            UpdateStatus.UP_TO_DATE -> Text(
                text = state.latestVersionName?.let {
                    "برنامه به‌روز است (آخرین نسخه: $it)."
                } ?: "برنامه به‌روز است.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )

            UpdateStatus.AVAILABLE -> Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "نسخهٔ جدید ${state.latestVersionName.orEmpty()} موجود است.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { releaseUrl?.let(onOpenRelease) },
                    enabled = releaseUrl != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("دریافت نسخهٔ جدید", fontWeight = FontWeight.SemiBold)
                }
            }

            UpdateStatus.FAILED -> Text(
                text = state.errorMessage ?: "بررسی به‌روزرسانی ناموفق بود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onCheck,
            enabled = !checking,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Sync,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    checking -> "در حال بررسی…"
                    state.status == UpdateStatus.IDLE -> "بررسی به‌روزرسانی"
                    else -> "بررسی دوباره"
                }
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "این بررسی فقط آخرین نسخهٔ انتشار عمومی GitHub را می‌خواند؛ " +
                "هیچ اطلاعات حساب یا گوشی فرستاده نمی‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IncomeProfileCard(
    type: IncomeType?,
    monthlyIncomeRials: Long,
    unit: AmountUnit,
    onEdit: () -> Unit,
    embedded: Boolean = false
) {
    val suggestion = OverdraftPolicy.suggestedLimitRials(type, monthlyIncomeRials)
    val statusText = when {
        type == null || monthlyIncomeRials <= 0L ->
            "هنوز ثبت نشده؛ برای پیشنهاد سقف اضافه برداشت حساب جاری آن را وارد کنید."

        else ->
            "${type.labelFa} • ${privateMoney(monthlyIncomeRials, unit)} در ماه"
    }
    val actionLabel = if (type == null) "ثبت" else "ویرایش"
    SettingsBlock(embedded = embedded) {
        if (embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEdit) {
                    Text(actionLabel)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Work,
                    accent = AppAccents.Emerald,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "شغل و درآمد ماهانه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onEdit) {
                    Text(actionLabel)
                }
            }
        }
        if (type != null && monthlyIncomeRials > 0L) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "پیشنهاد سقف اضافه برداشت: ${privateMoney(suggestion, unit)} " +
                    "(${OverdraftPolicy.suggestionFactorFa(type)}) — فقط یک پیشنهاد قابل ویرایش است.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IncomeProfileDialog(
    initialType: IncomeType?,
    initialIncomeRials: Long,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onSave: (IncomeType, Long) -> Unit
) {
    var type by remember { mutableStateOf(initialType) }
    var incomeInput by remember {
        mutableStateOf(
            if (initialIncomeRials > 0L) {
                MoneyFormatter.toUnitValue(initialIncomeRials, unit).takeIf { it > 0L }?.toString().orEmpty()
            } else {
                ""
            }
        )
    }
    val parsed = MoneyFormatter.parseToRials(incomeInput, unit)
    val valid = type != null && parsed != null && parsed > 0L

    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = { Text("شغل و درآمد ماهانه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "این اطلاعات فقط روی همین گوشی می‌ماند و برای پیشنهاد سقف " +
                        "اضافه برداشت حساب جاری استفاده می‌شود؛ سقف واقعی را بانک تعیین می‌کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IncomeType.entries.forEach { option ->
                    val selected = option == type
                    Surface(
                        onClick = { type = option },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        tonalElevation = if (selected) 0.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.labelFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = option.descriptionFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = incomeInput,
                    onValueChange = { value ->
                        incomeInput = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
                    },
                    label = {
                        Text(
                            when (type) {
                                IncomeType.FIXED_SALARY -> "حقوق ثابت ماهانه (${unit.labelFa})"
                                IncomeType.FLEXIBLE -> "میانگین درآمد ماهانه (${unit.labelFa})"
                                null -> "درآمد ماهانه (${unit.labelFa})"
                            }
                        )
                    },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (valid) {
                    val suggestion = OverdraftPolicy.suggestedLimitRials(type, parsed ?: 0L)
                    Text(
                        text = "پیشنهاد سقف اضافه برداشت: ${privateMoney(suggestion, unit)} " +
                            "(${OverdraftPolicy.suggestionFactorFa(type)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (valid) onSave(type!!, parsed ?: 0L) },
                enabled = valid
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun UnitCard(selected: AmountUnit, onSelect: (AmountUnit) -> Unit, embedded: Boolean = false) {
    SettingsBlock(embedded = embedded) {
        if (embedded) {
            Text(
                text = "واحد نمایش مبالغ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "مبالغ همیشه به ریال ذخیره می‌شوند؛ این تنظیم فقط نمایش و ورود را تغییر می‌دهد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Payments,
                    accent = AppAccents.Emerald,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "واحد نمایش مبالغ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "مبالغ همیشه به ریال ذخیره می‌شوند؛ این تنظیم فقط نمایش و ورود را تغییر می‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selected == AmountUnit.TOMAN,
                onClick = { onSelect(AmountUnit.TOMAN) },
                label = { Text("تومان") }
            )
            FilterChip(
                selected = selected == AmountUnit.RIAL,
                onClick = { onSelect(AmountUnit.RIAL) },
                label = { Text("ریال") }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "نمونه: ${UiMoney.display(1_500_000, AmountUnit.RIAL)} = " +
                UiMoney.display(1_500_000, AmountUnit.TOMAN),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SecurityCard(
    appLockEnabled: Boolean,
    appPasswordConfigured: Boolean,
    biometricUnlockEnabled: Boolean,
    patternUnlockEnabled: Boolean,
    biometricAvailable: Boolean,
    privacyMode: Boolean,
    onLockChange: (Boolean) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onPatternChange: (Boolean) -> Unit,
    onChangePassword: () -> Unit,
    onPrivacyChange: (Boolean) -> Unit,
    embedded: Boolean = false
) {
    SettingsBlock(embedded = embedded) {
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Security,
                    accent = AppAccents.Blue,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "امنیت",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "رمز برنامهٔ اجباری، اثر انگشت و الگو اختیاری، پنهان‌کردن مبالغ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "قفل برنامه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when {
                        appLockEnabled ->
                            "فعال است؛ با رمز برنامه باز می‌شود و پس از ۳۰ ثانیه پس‌زمینه دوباره قفل می‌شود."

                        appPasswordConfigured ->
                            "قفل خاموش است؛ رمز ذخیره‌شده با روشن‌کردن دوباره فعال می‌شود."

                        else ->
                            "با یک رمز مخصوص حساب‌یار از اطلاعات محافظت می‌کند."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = appLockEnabled, onCheckedChange = onLockChange)
        }

        if (appLockEnabled) {
            Spacer(Modifier.height(12.dp))
            UnlockMethodPicker(
                biometricUnlockEnabled = biometricUnlockEnabled && biometricAvailable,
                patternUnlockEnabled = patternUnlockEnabled,
                biometricAvailable = biometricAvailable,
                onSelect = { method ->
                    onBiometricChange(method.biometric)
                    onPatternChange(method.pattern)
                }
            )

            TextButton(
                onClick = onChangePassword,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("تغییر رمز برنامه")
            }
            Text(
                text = "اگر رمز را فراموش کنید، با قفل صفحهٔ دستگاه می‌توانید رمز تازه تعیین کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "حالت حریم خصوصی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "همهٔ مانده‌ها و مبالغ با «••••••» نمایش داده می‌شوند؛ فرم‌ها همچنان قابل ویرایش‌اند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = privacyMode, onCheckedChange = onPrivacyChange)
        }
    }
}

@Composable
private fun ThemeCard(selected: AppThemeMode, onSelect: (AppThemeMode) -> Unit, embedded: Boolean = false) {
    SettingsBlock(embedded = embedded) {
        if (embedded) {
            Text(
                text = "ظاهر برنامه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Palette,
                    accent = AppAccents.Violet,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ظاهر برنامه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "روشن، تیره یا هماهنگ با تنظیم گوشی.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val themeRowState = androidx.compose.foundation.lazy.rememberLazyListState()
        ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = themeRowState) {
            androidx.compose.foundation.lazy.LazyRow(
                state = themeRowState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(AppThemeMode.entries.size) { index ->
                    val mode = AppThemeMode.entries[index]
                    FilterChip(
                        selected = selected == mode,
                        onClick = { onSelect(mode) },
                        label = {
                            Text(
                                text = mode.labelFa,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = mode.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Compact single-choice selector. Used instead of inline chip rows so a setting with a
 * handful of values takes one line and stays readable in RTL.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingsDropdown(
    selected: T,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = label(selected),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    trailingIcon = {
                        if (option == selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun UnlockMethodPicker(
    biometricUnlockEnabled: Boolean,
    patternUnlockEnabled: Boolean,
    biometricAvailable: Boolean,
    onSelect: (UnlockMethod) -> Unit
) {
    val selected = when {
        biometricUnlockEnabled && patternUnlockEnabled -> UnlockMethod.BIOMETRIC_AND_PATTERN
        biometricUnlockEnabled -> UnlockMethod.BIOMETRIC
        patternUnlockEnabled -> UnlockMethod.PATTERN
        else -> UnlockMethod.PASSWORD
    }
    val options = UnlockMethod.entries.filter { !it.biometric || biometricAvailable }

    Text(
        text = "روش ورود",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = if (biometricAvailable) {
            "رمز برنامه همیشه کار می‌کند؛ اثر انگشت/چهره یا الگو فقط میانبر هستند."
        } else {
            "رمز برنامه همیشه کار می‌کند. حسگر اثر انگشت/چهره روی این دستگاه ثبت نشده است."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    SettingsDropdown(
        selected = selected,
        options = options,
        label = { it.labelFa },
        onSelect = onSelect
    )
}

/** The three shortcuts are one choice, so they live in a single dropdown. */
private enum class UnlockMethod(val labelFa: String, val biometric: Boolean, val pattern: Boolean) {
    PASSWORD("فقط رمز برنامه", biometric = false, pattern = false),
    BIOMETRIC("رمز + اثر انگشت/چهره", biometric = true, pattern = false),
    PATTERN("رمز + الگو", biometric = false, pattern = true),
    BIOMETRIC_AND_PATTERN("رمز + اثر انگشت/چهره + الگو", biometric = true, pattern = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupCard(
    isWorking: Boolean,
    autoBackupEnabled: Boolean,
    autoBackupStatus: String?,
    onToggleAutoBackup: (Boolean) -> Unit,
    onCreateBackup: () -> Unit,
    onCreateReceiptsBackup: () -> Unit,
    onCreateFullBackup: () -> Unit,
    onRestore: () -> Unit,
    onRestoreReceipts: () -> Unit,
    onRestoreFull: () -> Unit,
    onExportCsv: () -> Unit,
    embedded: Boolean = false
) {
    SettingsBlock(embedded = embedded) {
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Backup,
                    accent = AppAccents.Amber,
                    size = 40.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پشتیبان‌گیری و خروجی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "فایل‌ها را خودتان انتخاب می‌کنید؛ برنامه به حافظهٔ مشترک دسترسی ندارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "پشتیبان‌گیری خودکار (هر ۴ روز)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "هر ماه فایل ZIP فشرده بدون افت کیفیت شامل کل دیتابیس (DEFLATE-9) " +
                                "و عکس‌های رسید همان ماه با کیفیت اصلی در Download/HesabYarBackups",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = autoBackupEnabled,
                        onCheckedChange = onToggleAutoBackup
                    )
                }
                if (!autoBackupStatus.isNullOrBlank()) {
                    Text(
                        text = autoBackupStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (autoBackupEnabled) {
                    Text(
                        text = "اجرا در پس‌زمینه وابسته به تنظیمات باتری سیستم‌عامل است و " +
                            "تضمین ۱۰۰٪ ندارد؛ بکاپ دستی همیشه توصیه می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (isWorking) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }

        Text(
            text = "پشتیبان‌گیری و بازیابی دستی",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Row 1 (RTL): پشتیبان‌گیری عکس | پشتیبان‌گیری دیتا
            BackupSplitRow(
                firstLabel = "پشتیبان‌گیری عکس",
                secondLabel = "پشتیبان‌گیری دیتا",
                enabled = !isWorking,
                onFirstClick = onCreateReceiptsBackup,
                onSecondClick = onCreateBackup
            )
            // Row 2 (RTL): بازیابی عکس | بازیابی دیتا
            BackupSplitRow(
                firstLabel = "بازیابی عکس",
                secondLabel = "بازیابی دیتا",
                enabled = !isWorking,
                onFirstClick = onRestoreReceipts,
                onSecondClick = onRestore
            )
            // Row 3 (RTL): پشتیبان‌گیری عکس/دیتا | بازیابی عکس/دیتا
            BackupSplitRow(
                firstLabel = "پشتیبان‌گیری عکس/دیتا",
                secondLabel = "بازیابی عکس/دیتا",
                enabled = !isWorking,
                onFirstClick = onCreateFullBackup,
                onSecondClick = onRestoreFull
            )
            OutlinedButton(
                onClick = onExportCsv,
                enabled = !isWorking,
                shape = RoundedCornerShape(50),
                border = BorderStroke(
                    width = if (MaterialTheme.colorScheme.background == Color.Black) 1.3.dp else 1.dp,
                    color = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Text(
                    text = "خروجی CSV تراکنش‌ها (Excel)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "دیتا: فایل JSON • عکس: ZIP بدون افت • ترکیبی: کل دیتا + همه عکس‌ها در یک فایل ZIP",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupSplitRow(
    firstLabel: String,
    secondLabel: String,
    enabled: Boolean,
    onFirstClick: () -> Unit,
    onSecondClick: () -> Unit
) {
    val isPureBlack = MaterialTheme.colorScheme.background == Color.Black
    val colors = SegmentedButtonDefaults.colors(
        inactiveContainerColor = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surface,
        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
        inactiveBorderColor = MaterialTheme.colorScheme.outline,
        disabledInactiveContainerColor = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surface,
        disabledInactiveContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
        disabledInactiveBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
    )
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        SegmentedButton(
            selected = false,
            onClick = onFirstClick,
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            border = SegmentedButtonDefaults.borderStroke(
                color = if (enabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                },
                width = if (isPureBlack) 1.3.dp else 1.dp
            ),
            colors = colors,
            icon = {},
            label = {
                Text(
                    text = firstLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
        SegmentedButton(
            selected = false,
            onClick = onSecondClick,
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            border = SegmentedButtonDefaults.borderStroke(
                color = if (enabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                },
                width = if (isPureBlack) 1.3.dp else 1.dp
            ),
            colors = colors,
            icon = {},
            label = {
                Text(
                    text = secondLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
    }
}

@Composable
private fun PrivacyHeroCard(subtitle: String) {
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF00897B), Color(0xFF00695C), Color(0xFF003B35)),
            start = Offset.Zero,
            end = Offset(1000f, 700f)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(gradient)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.height * 1.2f,
                center = Offset(size.width * 0.95f, size.height * 0.05f)
            )
        }
        Row(modifier = Modifier.padding(16.dp)) {
            IconTile(
                icon = Icons.Outlined.Lock,
                size = 42.dp,
                containerColor = Color.White.copy(alpha = 0.18f),
                contentColor = Color.White
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "حریم خصوصی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }
    }
}

@Composable
private fun NotificationsCard(
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
    transactionAlertsEnabled: Boolean,
    onTransactionAlertsChange: (Boolean) -> Unit,
    budgetNotificationsEnabled: Boolean,
    onBudgetNotificationsChange: (Boolean) -> Unit,
    debtNotificationsEnabled: Boolean,
    onDebtNotificationsChange: (Boolean) -> Unit,
    embedded: Boolean = false
) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    SettingsBlock(embedded = embedded) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (notificationsEnabled) {
                    Icons.Outlined.NotificationsActive
                } else {
                    Icons.Outlined.NotificationsNone
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (notificationsEnabled) {
                        "اعلان‌های برنامه فعال است"
                    } else {
                        "اعلان‌های برنامه خاموش است"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (notificationsEnabled) {
                        "اعلان‌ها روی همین گوشی ساخته می‌شوند و مبلغی در متن آن‌ها نمی‌آید."
                    } else {
                        "برای دریافت یادآوری‌ها، اعلان‌ها را برای حساب‌یار در تنظیمات گوشی فعال کنید."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!notificationsEnabled) {
                TextButton(onClick = onEnableNotifications) {
                    Text("فعال‌سازی")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(Modifier.height(4.dp))
        NotificationToggleRow(
            title = "اعلان تراکنش‌های جدید",
            description = "بعد از ثبت تراکنش از پیامک، می‌پرسد «می‌خوای بنویسی برای چی بوده؟»؛ " +
                "با لمس آن جزئیات و انتخاب دسته‌بندی باز می‌شود.",
            checked = transactionAlertsEnabled,
            onCheckedChange = onTransactionAlertsChange
        )
        HorizontalDivider(color = dividerColor)
        NotificationToggleRow(
            title = "یادآور بودجه",
            description = "یادآوری برنامه‌ریزی بودجهٔ ماه بعد و هشدارهای ۸۰٪ و ۱۰۰٪ مصرف.",
            checked = budgetNotificationsEnabled,
            onCheckedChange = onBudgetNotificationsChange
        )
        HorizontalDivider(color = dividerColor)
        NotificationToggleRow(
            title = "یادآور بدهی‌ها",
            description = "یادآوری سررسید بدهی‌ها از ۳ روز قبل تا روز سررسید.",
            checked = debtNotificationsEnabled,
            onCheckedChange = onDebtNotificationsChange
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "همهٔ اعلان‌ها محلی‌اند و هیچ داده‌ای برای آن‌ها به اینترنت فرستاده نمی‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsBlock(embedded: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (embedded) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            content = content
        )
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

/**
 * One collapsed row in the Settings accordion, styled like a list item with an icon, a title,
 * a short end-aligned summary and a chevron that flips when the section is expanded.
 */
@Composable
private fun SettingsExpandableRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (expanded) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronLeft,
            contentDescription = if (expanded) "بستن بخش" else "باز کردن بخش",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    embedded: Boolean = false
) {
    SettingsBlock(embedded = embedded) {
        Row {
            IconTile(icon = icon, accent = accent, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun Context.openReleasePage(url: String) {
    if (!url.startsWith("https://")) return
    runCatching {
        startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

@Composable
private fun ThemePaletteSelector(
    selected: ir.hesabyar.app.util.AppThemePalette,
    onSelect: (ir.hesabyar.app.util.AppThemePalette) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "تم رنگی برنامه",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        val paletteRowState = androidx.compose.foundation.lazy.rememberLazyListState()
        ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = paletteRowState) {
            androidx.compose.foundation.lazy.LazyRow(
                state = paletteRowState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(ir.hesabyar.app.util.AppThemePalette.entries.size) { index ->
                    val palette = ir.hesabyar.app.util.AppThemePalette.entries[index]
                    val isSelected = palette == selected
                    val swatchColor = androidx.compose.ui.graphics.Color(palette.previewHex)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            swatchColor.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, swatchColor)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        },
                        modifier = Modifier.clickable { onSelect(palette) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(swatchColor)
                            )
                            Text(
                                text = palette.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconStyleSelector(
    selected: ir.hesabyar.app.util.AppIconStyle,
    onSelect: (ir.hesabyar.app.util.AppIconStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "سبک آیکون‌ها",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ir.hesabyar.app.util.AppIconStyle.entries.forEach { style ->
                val isSelected = style == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(style) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(24.dp * style.cornerFraction))
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 1f else 0.45f)
                                )
                        )
                        Text(
                            text = style.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontScaleSelector(
    selected: ir.hesabyar.app.util.AppFontScale,
    onSelect: (ir.hesabyar.app.util.AppFontScale) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "اندازه فونت",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ir.hesabyar.app.util.AppFontScale.entries.forEach { scale ->
                val isSelected = scale == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(scale) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = scale.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontFamilySelector(
    selected: ir.hesabyar.app.util.AppFontFamily,
    onSelect: (ir.hesabyar.app.util.AppFontFamily) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "فونت برنامه",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        val fontRowState = androidx.compose.foundation.lazy.rememberLazyListState()
        ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = fontRowState) {
            androidx.compose.foundation.lazy.LazyRow(
                state = fontRowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ir.hesabyar.app.util.AppFontFamily.entries.size) { index ->
                    val family = ir.hesabyar.app.util.AppFontFamily.entries[index]
                    val isSelected = family == selected
                    Surface(
                        modifier = Modifier.clickable { onSelect(family) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = family.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageCategoriesDialog(
    categories: List<ir.hesabyar.app.domain.model.Category>,
    archivedCategories: List<ir.hesabyar.app.domain.model.Category>,
    onAdd: (String, ir.hesabyar.app.domain.model.TransactionType) -> Unit,
    onArchive: (Long) -> Unit,
    onRestore: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newType by remember {
        mutableStateOf(ir.hesabyar.app.domain.model.TransactionType.EXPENSE)
    }
    var showArchived by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortAscending by remember { mutableStateOf(true) }

    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = { Text("مدیریت دسته‌بندی‌ها") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !showArchived,
                        onClick = { showArchived = false },
                        label = { Text("فعال (${categories.size})") }
                    )
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = true },
                        label = { Text("بایگانی‌شده (${archivedCategories.size})") }
                    )
                }

                if (!showArchived) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isExp = newType == ir.hesabyar.app.domain.model.TransactionType.EXPENSE
                        FilterChip(
                            selected = isExp,
                            onClick = { newType = ir.hesabyar.app.domain.model.TransactionType.EXPENSE },
                            label = { Text("هزینه") }
                        )
                        FilterChip(
                            selected = !isExp,
                            onClick = { newType = ir.hesabyar.app.domain.model.TransactionType.INCOME },
                            label = { Text("درآمد") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it.take(32) },
                            label = { Text("نام دسته جدید") },
                            trailingIcon = {
                                ir.hesabyar.app.presentation.components.VoiceInputButton(
                                    currentValue = newName,
                                    onTextResult = { newName = it.take(32) }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onAdd(newName, newType)
                                    newName = ""
                                }
                            }
                        ) {
                            Text("افزودن")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(32) },
                        label = { Text("جستجو...") },
                        trailingIcon = {
                            ir.hesabyar.app.presentation.components.VoiceInputButton(
                                currentValue = searchQuery,
                                onTextResult = { searchQuery = it.take(32) }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = true,
                        onClick = { sortAscending = !sortAscending },
                        label = { Text(if (sortAscending) "صعودی ↑" else "نزولی ↓") }
                    )
                }

                val baseList = if (showArchived) archivedCategories else categories
                val normalizedQuery = searchQuery.trim().lowercase()
                val filteredList = if (normalizedQuery.isEmpty()) {
                    baseList
                } else {
                    baseList.filter { it.name.lowercase().contains(normalizedQuery) }
                }
                val list = if (sortAscending) {
                    filteredList.sortedBy { it.name }
                } else {
                    filteredList.sortedByDescending { it.name }
                }
                if (list.isEmpty()) {
                    Text(
                        text = when {
                            normalizedQuery.isNotEmpty() -> "موردی مطابق جستجو پیدا نشد."
                            showArchived -> "هیچ دسته‌بندی بایگانی‌شده‌ای وجود ندارد."
                            else -> "هیچ دسته‌بندی فعالی وجود ندارد."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(list.size, key = { list[it].id }) { index ->
                            val cat = list[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${cat.name} (" +
                                        (
                                            if (cat.type == ir.hesabyar.app.domain.model.TransactionType.INCOME) {
                                                "درآمد"
                                            } else {
                                                "هزینه"
                                            }
                                            ) + ")",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (showArchived) {
                                    TextButton(onClick = { onRestore(cat.id) }) {
                                        Text("بازگردانی", color = MaterialTheme.colorScheme.primary)
                                    }
                                } else {
                                    TextButton(onClick = { onArchive(cat.id) }) {
                                        Text("بایگانی", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
