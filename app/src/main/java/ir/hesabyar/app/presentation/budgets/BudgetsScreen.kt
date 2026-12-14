package ir.hesabyar.app.presentation.budgets

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.BudgetProgressBar
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.privateDigits
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation
import ir.hesabyar.app.util.UiMoney
import kotlinx.coroutines.flow.collectLatest

private data class BudgetEditTarget(
    val accountId: Long,
    val bankName: String,
    val lastFour: String,
    val budgetRials: Long?,
    val tag: String?,
    val monthLabel: String,
    val isNextMonth: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    onBack: () -> Unit,
    viewModel: BudgetsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<BudgetEditTarget?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("بودجه ماهانه", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "بازگشت",
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    MonthSelector(
                        state = state,
                        onSelect = viewModel::selectMonth,
                    )
                }

                item {
                    BudgetSummaryCard(
                        state = state,
                        onPlanNextMonth = { viewModel.selectMonth(1) },
                    )
                }

                if (state.rows.isNotEmpty()) {
                    item { SectionHeader(title = "بودجه هر حساب") }
                    items(state.rows, key = { "account-${it.accountId}" }) { row ->
                        AccountBudgetRowCard(
                            row = row,
                            unit = state.amountUnit,
                            isNextMonth = state.isNextMonth,
                            nextMonthLabel = state.nextMonthLabel,
                            onClick = {
                                editing = BudgetEditTarget(
                                    accountId = row.accountId,
                                    bankName = row.bankName,
                                    lastFour = row.lastFour,
                                    budgetRials = row.budgetRials,
                                    tag = row.tag,
                                    monthLabel = state.selectedMonthLabel,
                                    isNextMonth = state.isNextMonth,
                                )
                            },
                        )
                    }
                }

                item {
                    Text(
                        text = "بودجه به حساب بسته می‌شود، نه به دسته‌بندی: همهٔ هزینه‌های همین حساب " +
                            "در این ماه سنجیده می‌شوند، از جمله تراکنش‌های پیامکی که دسته ندارند. " +
                            "انتقال بین حساب‌ها هزینه نیست و در بودجه حساب نمی‌شود. سقف هر ماه جداست؛ " +
                            "ماه بعد را از همین حالا می‌توانید برنامه‌ریزی کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }

                item { BudgetReminderCard() }
            }
        }
    }

    editing?.let { target ->
        BudgetEditDialog(
            target = target,
            unit = state.amountUnit,
            onDismiss = { editing = null },
            onSave = { budgetRials, tag ->
                viewModel.saveBudget(target.accountId, budgetRials, tag)
                editing = null
            },
        )
    }
}

@Composable
private fun MonthSelector(
    state: BudgetsUiState,
    onSelect: (Int) -> Unit,
) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !state.isNextMonth,
                onClick = { onSelect(0) },
                label = { Text("این ماه") },
            )
            FilterChip(
                selected = state.isNextMonth,
                onClick = { onSelect(1) },
                label = { Text("ماه بعد") },
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (state.isNextMonth) {
                "برنامه‌ریزی برای ${state.nextMonthLabel} — هیچ هزینه‌ای هنوز ثبت نشده است."
            } else {
                "${state.currentMonthLabel} — بودجهٔ ${state.nextMonthLabel} را هم می‌توانید از پیش تعیین کنید."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun BudgetSummaryCard(
    state: BudgetsUiState,
    onPlanNextMonth: () -> Unit,
) {
    val unit = state.amountUnit
    val summary = state.summary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.isNextMonth) "بودجه ماه بعد" else "بودجه این ماه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (state.isNextMonth) state.nextMonthLabel else state.currentMonthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!summary.hasBudgets) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.isNextMonth) {
                            "برای ماه بعد هنوز بودجه‌ای تعیین نکرده‌اید. اولین سقف را برای یکی از " +
                                "حساب‌ها بگذارید تا ابتدای ماه غافلگیر نشوید."
                        } else {
                            "هنوز برای هیچ حسابی بودجه تعیین نکرده‌اید. برای هر حساب یک سقف " +
                                "ماهانه بگذارید تا پیش از تمام شدن پول خبردار شوید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!state.isNextMonth && !state.hasNextMonthBudget) {
                    TextButton(onClick = onPlanNextMonth) {
                        Text("تعیین بودجهٔ ${state.nextMonthLabel}")
                    }
                }
                return@Column
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "${privateDigits(summary.totalSpentRials, unit)} از " +
                    privateMoney(summary.totalBudgetRials, unit),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(
                fraction = fractionOf(summary.totalSpentRials, summary.totalBudgetRials),
                overBudget = summary.isOverBudget,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.isNextMonth) {
                        "برنامه‌ریزی‌شده برای ${state.nextMonthLabel}"
                    } else if (summary.isOverBudget) {
                        "بیش از بودجه: ${privateMoney(-summary.remainingRials, unit)}"
                    } else {
                        "باقی‌مانده: ${privateMoney(summary.remainingRials, unit)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (summary.isOverBudget) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.usedPercent)}٪",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (summary.isOverBudget) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }

            if (!state.isNextMonth && !state.hasNextMonthBudget) {
                TextButton(onClick = onPlanNextMonth) {
                    Text("تعیین بودجهٔ ${state.nextMonthLabel}")
                }
            }
        }
    }
}

@Composable
private fun AccountBudgetRowCard(
    row: BudgetAccountRow,
    unit: AmountUnit,
    isNextMonth: Boolean,
    nextMonthLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BankLogo(
                bankName = row.bankName,
                colorHex = row.colorHex,
                size = 40.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${row.bankName} • ${PersianDigits.toPersian(row.lastFour)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TagLine(tag = row.tag)
                    }
                    if (row.hasBudget && !isNextMonth) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${PersianDigits.toPersian(row.usedPercent)}٪",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (row.isOverBudget) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }

                if (row.hasBudget) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isNextMonth) {
                            "بودجه: ${privateMoney(row.budgetRials ?: 0L, unit)}"
                        } else {
                            "${privateDigits(row.spentRials, unit)} از " +
                                privateMoney(row.budgetRials ?: 0L, unit)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isNextMonth) {
                        Spacer(Modifier.height(6.dp))
                        BudgetProgressBar(
                            fraction = fractionOf(row.spentRials, row.budgetRials ?: 0L),
                            overBudget = row.isOverBudget,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (row.isOverBudget) {
                                "بیش از بودجه: ${privateMoney(-row.remainingRials, unit)}"
                            } else {
                                "باقی‌مانده: ${privateMoney(row.remainingRials, unit)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (row.isOverBudget) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    } else {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "از ابتدای $nextMonthLabel محاسبه می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isNextMonth) {
                                "این ماه هنوز بودجه‌ای ندارد"
                            } else {
                                "این ماه: ${privateMoney(row.spentRials, unit)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "تعیین بودجه",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagLine(tag: String?) {
    if (tag != null) {
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Text(
            text = "برچسب (مثلاً حساب پس‌انداز)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BudgetReminderCard() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(budgetNotificationsEnabled(context)) }

    LifecycleResumeEffect(Unit) {
        enabled = budgetNotificationsEnabled(context)
        onPauseOrDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        enabled = granted && budgetNotificationsEnabled(context)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (enabled) {
                    Icons.Outlined.NotificationsActive
                } else {
                    Icons.Outlined.NotificationsNone
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (enabled) "اعلان‌های بودجه فعال است" else "اعلان‌های بودجه",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (enabled) {
                        "هنگام رسیدن هزینه‌های هر حساب به ۸۰٪ و ۱۰۰٪ بودجه و در روزهای آخر ماه " +
                            "برای تعیین بودجهٔ ماه بعد، اعلان محلی می‌گیرید."
                    } else {
                        "هشدار ۸۰٪ و ۱۰۰٪ بودجهٔ هر حساب و یادآور تعیین بودجهٔ ماه بعد را با " +
                            "اعلان محلی دریافت کنید."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!enabled) {
                TextButton(
                    onClick = {
                        if (needsNotificationPermission(context)) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    },
                ) {
                    Text("فعال‌سازی")
                }
            }
        }
    }
}

private fun needsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED

private fun budgetNotificationsEnabled(context: Context): Boolean {
    if (needsNotificationPermission(context)) return false
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun fractionOf(spent: Long, budget: Long): Float =
    if (budget <= 0L) 0f else (spent.toDouble() / budget.toDouble()).toFloat()

@Composable
private fun BudgetEditDialog(
    target: BudgetEditTarget,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onSave: (Long?, String?) -> Unit,
) {
    var input by rememberSaveable(target.accountId, target.monthLabel) {
        mutableStateOf(target.budgetRials?.let { UiMoney.inputValue(it, unit) } ?: "")
    }
    var tag by rememberSaveable(target.accountId) { mutableStateOf(target.tag.orEmpty()) }
    val parsed = MoneyFormatter.parseToRials(input, unit)
    val invalid = input.isNotBlank() && (parsed == null || parsed <= 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("بودجه حساب ${PersianDigits.toPersian(target.lastFour)}")
        },
        text = {
            Column {
                Text(
                    text = "سقف هزینهٔ ماهانهٔ کل این حساب برای «${target.monthLabel}»؛ مستقل از " +
                        "دسته‌بندی و شامل همهٔ هزینه‌های حساب.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it.take(24) },
                    label = { Text("برچسب حساب") },
                    placeholder = { Text("مثلاً حساب پس‌انداز") },
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        input = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    label = { Text("سقف بودجه") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    isError = invalid,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            invalid -> Text("مبلغ معتبر نیست.")
                            parsed != null && parsed > 0L -> AmountWordsPreview(
                                amountRials = parsed,
                                unit = unit,
                            )
                            else -> Text("خالی بگذارید تا این حساب در این ماه بودجه‌ای نداشته باشد.")
                        }
                    },
                )
                if (target.budgetRials != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { onSave(null, tag) }) {
                        Text(
                            text = "حذف بودجه",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(parsed?.takeIf { it > 0L }, tag) },
                enabled = !invalid,
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        },
    )
}
