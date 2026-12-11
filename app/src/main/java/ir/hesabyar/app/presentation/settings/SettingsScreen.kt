package ir.hesabyar.app.presentation.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.components.toPersianSummary
import ir.hesabyar.app.presentation.security.AppLockSetupDialog
import ir.hesabyar.app.presentation.security.BiometricAuthenticator
import ir.hesabyar.app.presentation.security.NewPasswordDialog
import ir.hesabyar.app.presentation.security.PasswordPromptDialog
import ir.hesabyar.app.presentation.security.PatternSetupDialog
import ir.hesabyar.app.presentation.security.findFragmentActivity
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.UiMoney
import ir.hesabyar.app.util.hasSmsPermissions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToSmsReview: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val amountUnit by viewModel.amountUnit.collectAsStateWithLifecycle()
    val autoApplySmsBalance by viewModel.autoApplySmsBalance.collectAsStateWithLifecycle()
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
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var senderToAttach by remember { mutableStateOf<String?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }
    var showLockSetup by remember { mutableStateOf(false) }
    var showDisableLock by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showNewPassword by remember { mutableStateOf(false) }
    var showPatternSetup by remember { mutableStateOf(false) }
    var showRecoveredPassword by remember { mutableStateOf(false) }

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
    val todayStamp = remember { JalaliDate.today().formatNumericLatin().replace('/', '-') }
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::exportBackup) }
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::restoreBackup) }
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> uri?.let(viewModel::exportCsv) }
    var hasSmsPermission by remember { mutableStateOf(context.hasSmsPermissions()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasSmsPermission = context.hasSmsPermissions()
    }

    LaunchedEffect(Unit) {
        hasSmsPermission = context.hasSmsPermissions()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("تنظیمات", fontWeight = FontWeight.Bold) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard(
                icon = Icons.Outlined.Lock,
                title = "حریم خصوصی",
                subtitle = "همهٔ داده‌ها فقط روی همین دستگاه ذخیره می‌شوند. تنها اتصال شبکه، دریافت قیمت لحظه‌ای ارزهای دیجیتال از نوبیتکس است؛ هیچ حساب، تحلیل‌گر یا همگام‌سازی ابری وجود ندارد.",
            )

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
                    if (enabled) showPatternSetup = true else {
                        viewModel.setPatternUnlockEnabled(false)
                    }
                },
                onChangePassword = { showChangePassword = true },
                onPrivacyChange = viewModel::setPrivacyMode,
            )

            ThemeCard(
                selected = themeMode,
                onSelect = viewModel::setThemeMode,
            )

            BackupCard(
                isWorking = backupState.isWorking,
                onCreateBackup = {
                    createBackupLauncher.launch("hesabyar-backup-$todayStamp.json")
                },
                onRestore = { confirmRestore = true },
                onExportCsv = {
                    createCsvLauncher.launch("hesabyar-transactions-$todayStamp.csv")
                },
            )

            SmsAutomationCard(
                hasPermission = hasSmsPermission,
                pendingReviewCount = pendingReviewCount,
                syncState = syncState,
                autoApplySmsBalance = autoApplySmsBalance,
                onAutoApplySmsBalanceChange = viewModel::setAutoApplySmsBalance,
                onRequestPermission = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.RECEIVE_SMS,
                            Manifest.permission.READ_SMS,
                        ),
                    )
                },
                onOpenSettings = context::openAppSettings,
                onSync = viewModel::syncHistoricalSms,
                onReview = onNavigateToSmsReview,
            )

            DetectedSendersCard(
                senders = detectedSenders,
                hasAccounts = accounts.isNotEmpty(),
                onAdd = { senderToAttach = it },
                onIgnore = viewModel::forgetSender,
            )

            UnitCard(
                selected = amountUnit,
                onSelect = viewModel::setAmountUnit,
            )

            Text(
                text = "نقشه راه",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )

            RoadmapRow(
                title = "فاز ۴ — دستیار مالی",
                subtitle = "بودجهٔ ماهانهٔ هر حساب (مستقل از دسته‌بندی، با امکان برنامه‌ریزی ماه بعد و " +
                    "یادآور پایان ماه)، قلک پس‌انداز با افزودن سریع مبلغ و تحلیل ۵۰/۳۰/۲۰ با ثبت " +
                    "دستی مبالغ فعال شدند؛ یادآور آستانهٔ ۸۰٪ و ۱۰۰٪ بودجه در ادامهٔ فاز ۴ اضافه می‌شود.",
            )

            SettingsCard(
                icon = Icons.Outlined.Info,
                title = "درباره حساب‌یار",
                subtitle = "نسخه ${BuildConfig.VERSION_NAME} — ساخته‌شده با Kotlin، Jetpack Compose و Room. آفلاین به‌صورت پیش‌فرض؛ تنها اتصال، قیمت ارز از نوبیتکس است.",
            )
        }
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
            },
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
                            onError = {},
                        )
                    }
                }
            } else {
                null
            },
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
                            onError = {},
                        )
                    }
                }
            } else {
                null
            },
        )
    }

    if (showNewPassword) {
        NewPasswordDialog(
            onDismiss = { showNewPassword = false },
            onSubmit = { password ->
                viewModel.changeAppPassword(password)
                showNewPassword = false
            },
        )
    }

    if (showRecoveredPassword) {
        NewPasswordDialog(
            onDismiss = { showRecoveredPassword = false },
            onSubmit = { password ->
                viewModel.changeAppPassword(password)
                showRecoveredPassword = false
            },
        )
    }

    if (showPatternSetup) {
        PatternSetupDialog(
            onDismiss = { showPatternSetup = false },
            onSubmit = { pattern ->
                viewModel.setPatternUnlockEnabled(true, pattern)
                showPatternSetup = false
            },
        )
    }

    val pendingSender = senderToAttach
    if (pendingSender != null) {
        AlertDialog(
            onDismissRequest = { senderToAttach = null },
            title = { Text("افزودن شناسهٔ فرستنده") },
            text = {
                Column {
                    Text(
                        text = "شناسه «$pendingSender» به کدام حساب اضافه شود؟ پیامک‌های بعدی این حساب با همین شناسه ثبت می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (accounts.isEmpty()) {
                        Text(
                            text = "هنوز حسابی نساخته‌اید. ابتدا در بخش حساب‌ها یک حساب اضافه کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        accounts.forEach { account ->
                            TextButton(
                                onClick = {
                                    viewModel.addSenderToAccount(pendingSender, account.id)
                                    senderToAttach = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = account.cardLabel(),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = account.bankName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            },
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("بازیابی پشتیبان") },
            text = {
                Text(
                    "همهٔ حساب‌ها، تراکنش‌ها، دسته‌بندی‌ها و قلک‌ها با محتوای فایل انتخابی" +
                        " جایگزین می‌شوند. این کار قابل بازگشت نیست؛ ابتدا از داده‌های فعلی" +
                        " پشتیبان بگیرید.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestore = false
                        openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                ) { Text("انتخاب فایل") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun DetectedSendersCard(
    senders: List<DetectedSender>,
    hasAccounts: Boolean,
    onAdd: (String) -> Unit,
    onIgnore: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "شناسه‌های فرستندهٔ شناسایی‌شده",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "پیامک‌های بانکی از این شماره‌ها آمده اما به هیچ حسابی وصل نیستند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (senders.isEmpty()) {
                Text(
                    text = "فعلاً شناسهٔ جدیدی پیدا نشده است. اگر پیامک بانکی ثبت نشد، شناسهٔ فرستنده " +
                        "را در فرم همان حساب وارد کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                senders.forEach { sender ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sender.sender,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    sender.bankName?.let { append(it).append(" · ") }
                                    append(
                                        "${PersianDigits.toPersian(sender.messageCount)} پیامک",
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { onAdd(sender.sender) },
                            enabled = hasAccounts,
                        ) { Text("افزودن به حساب") }
                        IconButton(onClick = { onIgnore(sender.sender) }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "نادیده گرفتن",
                                modifier = Modifier.size(18.dp),
                            )
                        }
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
    autoApplySmsBalance: Boolean,
    onAutoApplySmsBalanceChange: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onSync: () -> Unit,
    onReview: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پیامک‌های بانکی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (hasPermission) {
                            "فعال است؛ تراکنش‌های بانکی خودکار ثبت می‌شوند."
                        } else {
                            "برای ثبت خودکار، اجازه پیامک لازم است."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = if (hasPermission) {
                    "فقط پیامک‌هایی ثبت می‌شوند که شناسهٔ فرستنده‌شان روی یک حساب ثبت شده باشد؛ در نتیجه پیامک اپراتور یا رسیدهای شخصی وارد نمی‌شوند."
                } else {
                    "برای ثبت خودکار، شناسهٔ فرستندهٔ بانک را در فرم حساب وارد کنید. رد کردن اجازه، ثبت دستی را محدود نمی‌کند."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ثبت خودکار ماندهٔ بانک",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (autoApplySmsBalance) {
                            "پیامکِ دارای مانده، موجودی حساب را مستقیماً تنظیم می‌کند (با ثبت سابقه)."
                        } else {
                            "غیرفعال است؛ مغایرت موجودی برای تأیید شما در صندوق بررسی می‌ماند."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoApplySmsBalance,
                    onCheckedChange = onAutoApplySmsBalanceChange,
                )
            }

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
                    enabled = !syncState.isSyncing,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                syncState.summary?.let { summary ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = summary.toPersianSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                syncState.error?.let { error ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onReview) {
                    Text(
                        if (pendingReviewCount > 0) {
                            "بررسی پیامک‌ها (${PersianDigits.toPersian(pendingReviewCount)})"
                        } else {
                            "بررسی پیامک‌ها"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitCard(
    selected: AmountUnit,
    onSelect: (AmountUnit) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "واحد نمایش مبالغ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "مبالغ همیشه به ریال ذخیره می‌شوند؛ این تنظیم فقط نمایش و ورود را تغییر می‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selected == AmountUnit.TOMAN,
                    onClick = { onSelect(AmountUnit.TOMAN) },
                    label = { Text("تومان") },
                )
                FilterChip(
                    selected = selected == AmountUnit.RIAL,
                    onClick = { onSelect(AmountUnit.RIAL) },
                    label = { Text("ریال") },
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "نمونه: ${UiMoney.display(1_500_000, AmountUnit.RIAL)} = " +
                    UiMoney.display(1_500_000, AmountUnit.TOMAN),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "امنیت",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "رمز برنامهٔ اجباری، اثر انگشت و الگو اختیاری، پنهان‌کردن مبالغ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "قفل برنامه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    },
                )

                TextButton(
                    onClick = onChangePassword,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("تغییر رمز برنامه")
                }
                Text(
                    text = "اگر رمز را فراموش کنید، با قفل صفحهٔ دستگاه می‌توانید رمز تازه تعیین کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "حالت حریم خصوصی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "همهٔ مانده‌ها و مبالغ با «••••••» نمایش داده می‌شوند؛ فرم‌ها همچنان قابل ویرایش‌اند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = privacyMode, onCheckedChange = onPrivacyChange)
            }
        }
    }
}

@Composable
private fun ThemeCard(
    selected: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ظاهر برنامه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "روشن، تیره یا هماهنگ با تنظیم گوشی.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selected == mode,
                        onClick = { onSelect(mode) },
                        label = { Text(mode.labelFa) },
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
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier,
    ) {
        OutlinedTextField(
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
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal,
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
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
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
    onSelect: (UnlockMethod) -> Unit,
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
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        text = if (biometricAvailable) {
            "رمز برنامه همیشه کار می‌کند؛ اثر انگشت/چهره یا الگو فقط میانبر هستند."
        } else {
            "رمز برنامه همیشه کار می‌کند. حسگر اثر انگشت/چهره روی این دستگاه ثبت نشده است."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    SettingsDropdown(
        selected = selected,
        options = options,
        label = { it.labelFa },
        onSelect = onSelect,
    )
}

/** The three shortcuts are one choice, so they live in a single dropdown. */
private enum class UnlockMethod(
    val labelFa: String,
    val biometric: Boolean,
    val pattern: Boolean,
) {
    PASSWORD("فقط رمز برنامه", biometric = false, pattern = false),
    BIOMETRIC("رمز + اثر انگشت/چهره", biometric = true, pattern = false),
    PATTERN("رمز + الگو", biometric = false, pattern = true),
    BIOMETRIC_AND_PATTERN("رمز + اثر انگشت/چهره + الگو", biometric = true, pattern = true),
}

@Composable
private fun BackupCard(
    isWorking: Boolean,
    onCreateBackup: () -> Unit,
    onRestore: () -> Unit,
    onExportCsv: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پشتیبان‌گیری و خروجی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "فایل‌ها را خودتان انتخاب می‌کنید؛ برنامه به حافظهٔ مشترک دسترسی ندارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isWorking) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onCreateBackup,
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("ساخت فایل پشتیبان JSON")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRestore,
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("بازیابی از فایل پشتیبان")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onExportCsv,
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Outlined.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("خروجی CSV تراکنش‌ها (Excel)")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "پشتیبان شامل حساب‌ها، تراکنش‌ها، دسته‌بندی‌ها، قلک‌ها و مبالغ تحلیل ۵۰/۳۰/۲۰ " +
                    "است. فایل CSV با UTF-8 و BOM ساخته می‌شود تا فارسی در Excel درست نمایش داده شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RoadmapRow(
    title: String,
    subtitle: String,
    status: String = "در انتظار",
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (status == "فعال") {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (status == "فعال") {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
