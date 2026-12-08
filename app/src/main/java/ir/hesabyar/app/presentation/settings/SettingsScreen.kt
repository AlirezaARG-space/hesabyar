package ir.hesabyar.app.presentation.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.DetectedSender
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.UiMoney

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

    val snackbarHostState = remember { SnackbarHostState() }
    var senderToAttach by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    val context = LocalContext.current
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
                title = "فاز ۲ — خودکارسازی پیامک",
                subtitle = "خواندن پیامک‌های بانکی، تشخیص درآمد/هزینه، حذف تکراری‌ها و بررسی پیامک‌های مبهم.",
                status = "فعال",
            )
            RoadmapRow(
                title = "فاز ۳ — تحلیل و امنیت",
                subtitle = "انتقال بین حساب‌ها، نمودارها، قفل بیومتریک، حالت حریم خصوصی، پشتیبان‌گیری JSON و خروجی CSV.",
            )
            RoadmapRow(
                title = "فاز ۴ — دستیار مالی",
                subtitle = "بودجه ماهانه دسته‌بندی‌ها، قلک پس‌انداز و تحلیل قاعده ۵۰/۳۰/۲۰.",
            )

            SettingsCard(
                icon = Icons.Outlined.Info,
                title = "درباره حساب‌یار",
                subtitle = "نسخه ${BuildConfig.VERSION_NAME} — ساخته‌شده با Kotlin، Jetpack Compose و Room. آفلاین به‌صورت پیش‌فرض؛ تنها اتصال، قیمت ارز از نوبیتکس است.",
            )
        }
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
                                        text = account.bankName,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "کارت •••• ${PersianDigits.toPersian(account.lastFourDigits)}",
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

private fun SmsSyncSummary.toPersianSummary(): String {
    fun p(value: Int) = PersianDigits.toPersian(value)
    val base = "بررسی‌شده: ${p(scanned)} · ثبت‌شده: ${p(inserted)} · تکراری: ${p(duplicates)} · " +
        "در انتظار بررسی: ${p(queued)} · نادیده‌گرفته: ${p(ignored + failed)}"
    return if (ignored > 0) {
        "$base\nاگر پیامک بانکی نادیده مانده، شناسهٔ فرستندهٔ آن را در بخش «شناسه‌های فرستنده» به حساب اضافه کنید."
    } else {
        base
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

private fun Context.hasSmsPermissions(): Boolean {
    val receive = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.RECEIVE_SMS,
    ) == PackageManager.PERMISSION_GRANTED
    val read = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.READ_SMS,
    ) == PackageManager.PERMISSION_GRANTED
    return receive && read
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
