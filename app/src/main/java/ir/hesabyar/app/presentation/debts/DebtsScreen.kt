package ir.hesabyar.app.presentation.debts

import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.components.maskedCardOrAccount
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.components.AppTopBar
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankLogoSmall
import ir.hesabyar.app.presentation.components.BudgetProgressBar
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.JalaliDatePickerDialog
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.privateDigits
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation
import ir.hesabyar.app.util.UiMoney
import kotlinx.coroutines.flow.collectLatest

private data class DebtEditTarget(
    val id: Long = 0L,
    val title: String = "",
    val creditor: String? = null,
    val kind: DebtKind = DebtKind.BANK,
    val accountId: Long? = null,
    val totalRials: Long? = null,
    val paidRials: Long = 0L,
    val isContinuous: Boolean = false,
    val dueDate: JalaliDate? = null,
    val createdAt: Long = 0L,
    val autoLinkSms: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    onBack: () -> Unit,
    viewModel: DebtsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<DebtEditTarget?>(null) }
    var deleting by remember { mutableStateOf<DebtRow?>(null) }
    var paying by remember { mutableStateOf<DebtRow?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "بدهی‌ها",
                icon = Icons.Outlined.CreditScore,
                iconAccent = AppAccents.Rose,
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = DebtEditTarget() }) {
                Icon(Icons.Outlined.Add, contentDescription = "ثبت بدهی")
            }
        },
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.summary.hasDebts) {
                    item { DebtSummaryCard(state) }
                    item { SectionHeader(title = "بدهی‌های من") }
                    items(state.rows, key = { it.id }) { row ->
                        DebtCard(
                            row = row,
                            unit = state.amountUnit,
                            onClick = {
                                editing = DebtEditTarget(
                                    id = row.id,
                                    title = row.title,
                                    creditor = row.creditor,
                                    kind = row.kind,
                                    accountId = row.accountId,
                                    totalRials = row.totalRials,
                                    paidRials = row.paidRials,
                                    isContinuous = row.isContinuous,
                                    dueDate = row.dueDate,
                                    createdAt = row.createdAt,
                                    autoLinkSms = row.autoLinkSms,
                                )
                            },
                            onDelete = { deleting = row },
                            onPay = { paying = row },
                        )
                    }
                } else {
                    item {
                        EmptyState(
                            icon = Icons.Outlined.CreditScore,
                            title = "هنوز بدهی‌ای ثبت نکرده‌اید",
                            subtitle = "بدهی‌های بانکی، قرض‌ها یا بدهی‌های مستمر را ثبت کنید تا " +
                                "باقی‌مانده، سررسید و میزان بازپرداخت هر کدام را ببینید.",
                            actionText = "ثبت بدهی",
                            onAction = { editing = DebtEditTarget() },
                        )
                    }
                }

                item {
                    Text(
                        text = "بدهی مستمر سررسید ندارد و هیچ‌وقت معوق نمی‌شود؛ بدهی بانکی را " +
                            "می‌توانید به یکی از حساب‌هایتان وصل کنید. تراکنش‌های پیامکی همان حساب " +
                            "که واژه‌هایی مثل قسط، وام یا تسهیلات دارند، اگر گزینهٔ «ثبت خودکار " +
                            "پرداخت از پیامک» روشن باشد، خودکار به بدهی وصل می‌شوند و از باقی‌مانده " +
                            "کم می‌کنند. هر هزینهٔ دیگر (پیامکی یا دستی) را هم می‌توانید از صفحهٔ " +
                            "جزئیات همان تراکنش بهصورت دستی به یک بدهی وصل یا از آن جدا کنید. «ثبت " +
                            "پرداخت» برای پرداخت‌های نقدی و بدون تراکنش است و فقط باقی‌ماندهٔ بدهی را " +
                            "کم می‌کند. برای بدهی‌های سررسیددار، سه روز مانده به سررسید یک یادآور " +
                            "محلی فرستاده می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }

                item { DebtReminderCard() }
            }
        }
    }

    editing?.let { target ->
        DebtEditDialog(
            target = target,
            accounts = state.accounts,
            unit = state.amountUnit,
            onDismiss = { editing = null },
            onSave = { title, creditor, kind, accountId, totalRials, paidRials, isContinuous, dueDate, autoLinkSms ->
                viewModel.saveDebt(
                    id = target.id,
                    title = title,
                    creditor = creditor,
                    kind = kind,
                    accountId = accountId,
                    totalRials = totalRials,
                    paidRials = paidRials,
                    isContinuous = isContinuous,
                    dueDate = dueDate,
                    autoLinkSms = autoLinkSms,
                    createdAt = target.createdAt,
                )
                editing = null
            },
        )
    }

    paying?.let { row ->
        DebtPaymentDialog(
            row = row,
            unit = state.amountUnit,
            onDismiss = { paying = null },
            onPay = { amount ->
                viewModel.addPayment(row.id, amount)
                paying = null
            },
        )
    }

    deleting?.let { row ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف بدهی") },
            text = { Text("بدهی «${row.title}» حذف شود؟ این کار قابل بازگشت نیست.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDebt(row.id)
                        deleting = null
                    },
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun DebtSummaryCard(state: DebtsUiState) {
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
                    text = "جمع بدهی‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.activeCount)} بدهی فعال از " +
                        "${PersianDigits.toPersian(summary.debtCount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "باقی‌ماندهٔ بدهی‌ها",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = privateMoney(summary.remainingRials, unit),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (summary.overdueCount > 0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            BudgetProgressBar(fraction = summary.progressFraction, overBudget = false)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "پرداخت‌شده: ${privateDigits(summary.paidRials, unit)} از " +
                        privateMoney(summary.totalRials, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.paidPercent)}٪",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (summary.overdueCount > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${PersianDigits.toPersian(summary.overdueCount)} بدهی سررسید گذشته",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun DebtCard(
    row: DebtRow,
    unit: AmountUnit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPay: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (row.kind == DebtKind.BANK) {
                        Icons.Outlined.AccountBalance
                    } else {
                        Icons.Outlined.Person
                    },
                    contentDescription = null,
                    tint = if (row.isOverdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "حذف ${row.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Text(
                text = debtSubtitle(row),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "پرداخت‌شده: ${privateDigits(row.paidRials, unit)} از " +
                    privateMoney(row.totalRials, unit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            BudgetProgressBar(fraction = row.progressFraction, overBudget = row.isOverdue)
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = debtBalanceLabel(row, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        row.isSettled -> MaterialTheme.colorScheme.primary
                        row.isOverdue || row.isDueToday -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (row.isSettled) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${PersianDigits.toPersian(row.paidPercent)}٪",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (row.isSettled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Spacer(Modifier.height(6.dp))
            DebtTimingRow(row = row)

            if (row.autoLinkSms && !row.isSettled) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ثبت خودکار پرداخت از پیامک این حساب فعال است",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (!row.isSettled) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPay,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("ثبت پرداخت")
                }
            }
        }
    }
}

private fun debtSubtitle(row: DebtRow): String = buildList {
    add(if (row.kind == DebtKind.BANK) "بدهی بانکی" else "بدهی شخصی")
    row.creditor?.let(::add)
    row.accountLabel?.let(::add)
}.joinToString(" • ")

@Composable
private fun debtBalanceLabel(row: DebtRow, unit: AmountUnit): String = when {
    row.isSettled -> "تسویه شد."
    row.isOverdue -> "سررسید گذشته؛ ${privateMoney(row.remainingRials, unit)} مانده"
    row.isDueToday -> "سررسید امروز؛ ${privateMoney(row.remainingRials, unit)} مانده"
    row.isContinuous -> "بدهی مستمر؛ ${privateMoney(row.remainingRials, unit)} مانده"
    else -> "باقی‌مانده: ${privateMoney(row.remainingRials, unit)}"
}

@Composable
private fun DebtTimingRow(row: DebtRow) {
    if (row.isContinuous) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AllInclusive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "مستمر (بدون سررسید)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val due = row.dueDate ?: return
    val daysLeft = row.daysLeft
    val text = buildString {
        append("سررسید: ")
        append(due.formatShort())
        if (!row.isSettled && daysLeft != null) {
            append(" • ")
            append(
                when {
                    daysLeft > 0L -> "${PersianDigits.toPersian(daysLeft)} روز مانده"
                    daysLeft == 0L -> "امروز"
                    else -> "${PersianDigits.toPersian(-daysLeft)} روز گذشته"
                },
            )
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = null,
            tint = if (row.isOverdue || row.isDueToday) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (row.isOverdue || row.isDueToday) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtPaymentDialog(
    row: DebtRow,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onPay: (Long) -> Unit,
) {
    var input by rememberSaveable(row.id, row.remainingRials) { mutableStateOf("") }
    val parsed = MoneyFormatter.parseToRials(input, unit)
    val invalidAmount = input.isNotBlank() && (parsed == null || parsed <= 0L)
    val overRemaining = parsed != null && parsed > row.remainingRials

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت پرداخت") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "باقی‌مانده: ${privateMoney(row.remainingRials, unit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = input,
                    onValueChange = { value ->
                        input = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("مبلغ پرداخت") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    isError = invalidAmount || overRemaining,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            overRemaining -> Text("مبلغ پرداخت از باقی‌ماندهٔ بدهی بیشتر است.")
                            invalidAmount -> Text("مبلغ پرداخت معتبر نیست.")
                            parsed != null && parsed > 0L -> AmountWordsPreview(
                                amountRials = parsed,
                                unit = unit,
                            )
                            else -> Text("هر چقدر پرداخت کرده‌اید وارد کنید.")
                        }
                    },
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { input = UiMoney.inputValue(row.remainingRials, unit) },
                ) {
                    Text("تسویهٔ کامل (${privateMoney(row.remainingRials, unit)})")
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "این مبلغ فقط از باقی‌ماندهٔ بدهی کم می‌کند و تراکنشی نمی‌سازد؛ " +
                        "تراکنش‌های پیامکی را از صفحهٔ همان تراکنش به بدهی وصل کنید.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = parsed
                    if (amount != null && amount > 0L && amount <= row.remainingRials) {
                        onPay(amount)
                    }
                },
                enabled = parsed != null && parsed > 0L && parsed <= row.remainingRials,
            ) {
                Text("ثبت پرداخت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtEditDialog(
    target: DebtEditTarget,
    accounts: List<Account>,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        creditor: String?,
        kind: DebtKind,
        accountId: Long?,
        totalRials: Long,
        paidRials: Long,
        isContinuous: Boolean,
        dueDate: JalaliDate?,
        autoLinkSms: Boolean,
    ) -> Unit,
) {
    val key = target.id to target.title
    var title by rememberSaveable(key) { mutableStateOf(target.title) }
    var creditor by rememberSaveable(key) { mutableStateOf(target.creditor.orEmpty()) }
    var kind by rememberSaveable(key) { mutableStateOf(target.kind) }
    var accountId by rememberSaveable(key) { mutableStateOf(target.accountId) }
    var totalInput by rememberSaveable(key) {
        mutableStateOf(target.totalRials?.let { UiMoney.inputValue(it, unit) } ?: "")
    }
    var paidInput by rememberSaveable(key) {
        mutableStateOf(if (target.paidRials > 0L) UiMoney.inputValue(target.paidRials, unit) else "")
    }
    var isContinuous by rememberSaveable(key) { mutableStateOf(target.isContinuous) }
    var autoLinkSms by rememberSaveable(key) {
        mutableStateOf(target.autoLinkSms || target.id == 0L)
    }
    var dueDate by remember(key) { mutableStateOf(target.dueDate) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedTotal = MoneyFormatter.parseToRials(totalInput, unit)
    val parsedPaid = if (paidInput.isBlank()) 0L else MoneyFormatter.parseToRials(paidInput, unit)
    val totalInvalid = totalInput.isNotBlank() && (parsedTotal == null || parsedTotal <= 0L)
    val paidInvalid = paidInput.isNotBlank() && (parsedPaid == null || parsedPaid < 0L)
    val paidOverTotal = parsedTotal != null && parsedPaid != null && parsedPaid > parsedTotal
    val missingDueDate = !isContinuous && dueDate == null
    val canSave = title.isNotBlank() &&
        parsedTotal != null && parsedTotal > 0L &&
        !totalInvalid && !paidInvalid && !paidOverTotal &&
        parsedPaid != null && !missingDueDate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target.id == 0L) "ثبت بدهی جدید" else "ویرایش بدهی") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "بدهی‌ای که دارید را با مبلغ اصل، مبلغ پرداخت‌شده و زمان‌بندی آن ثبت کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("عنوان بدهی") },
                    placeholder = {
                        Text(if (kind == DebtKind.BANK) "مثلاً وام مسکن" else "مثلاً قرض از دوست")
                    },
                    singleLine = true,
                )

                Text(
                    text = "نوع بدهی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == DebtKind.BANK,
                        onClick = { kind = DebtKind.BANK },
                        label = { Text("بانکی") },
                    )
                    FilterChip(
                        selected = kind == DebtKind.PERSONAL,
                        onClick = {
                            kind = DebtKind.PERSONAL
                            accountId = null
                        },
                        label = { Text("شخصی / سایر") },
                    )
                }

                if (kind == DebtKind.BANK) {
                    DebtAccountSelector(
                        accounts = accounts,
                        selectedId = accountId,
                        label = "حساب مرتبط (اختیاری)",
                        noneLabel = "بدون حساب مرتبط",
                        onSelected = { accountId = it },
                    )
                }

                if (kind == DebtKind.BANK && accountId != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ثبت خودکار پرداخت از پیامک",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "اگر پیامک بانکی همین حساب واژه‌هایی مثل قسط، وام یا " +
                                    "تسهیلات داشته باشد، تراکنش آن خودکار به این بدهی وصل و " +
                                    "به‌عنوان پرداخت ثبت می‌شود.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = autoLinkSms,
                            onCheckedChange = { autoLinkSms = it },
                        )
                    }
                }

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = creditor,
                    onValueChange = { creditor = it.take(40) },
                    label = {
                        Text(
                            if (kind == DebtKind.BANK) {
                                "نام بانک یا وام (اختیاری)"
                            } else {
                                "طلبکار (اختیاری)"
                            },
                        )
                    },
                    placeholder = {
                        Text(if (kind == DebtKind.BANK) "مثلاً بانک ملی — وام مسکن" else "مثلاً علی")
                    },
                    singleLine = true,
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = totalInput,
                    onValueChange = { value ->
                        totalInput = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    label = { Text("اصل بدهی") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    isError = totalInvalid,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            totalInvalid -> Text("مبلغ بدهی معتبر نیست.")
                            parsedTotal != null && parsedTotal > 0L -> AmountWordsPreview(
                                amountRials = parsedTotal,
                                unit = unit,
                            )
                            else -> Text("کل مبلغی که باید پس بدهید.")
                        }
                    },
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = paidInput,
                    onValueChange = { value ->
                        paidInput = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    label = { Text("تا امروز پرداخت کرده‌اید") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    isError = paidInvalid || paidOverTotal,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            paidOverTotal -> Text("مبلغ پرداختی نمی‌تواند از اصل بدهی بیشتر باشد.")
                            paidInvalid -> Text("مبلغ پرداختی معتبر نیست.")
                            parsedPaid != null && parsedPaid > 0L -> AmountWordsPreview(
                                amountRials = parsedPaid,
                                unit = unit,
                            )
                            else -> Text("خالی یعنی هنوز چیزی پرداخت نکرده‌اید.")
                        }
                    },
                )

                Text(
                    text = "زمان‌بندی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isContinuous,
                        onClick = { isContinuous = false },
                        label = { Text("سررسیددار") },
                    )
                    FilterChip(
                        selected = isContinuous,
                        onClick = {
                            isContinuous = true
                            dueDate = null
                        },
                        label = { Text("مستمر (بدون سررسید)") },
                    )
                }

                if (isContinuous) {
                    Text(
                        text = "بدهی مستمر سررسید مشخصی ندارد (مثلاً بدهی جاری یا قرضی که " +
                            "بازپرداختش زمان‌بندی نشده) و هیچ‌وقت معوق نمایش داده نمی‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = dueDate?.let { "سررسید: ${it.formatShort()}" }
                                    ?: "انتخاب تاریخ سررسید",
                            )
                        }
                    }
                    if (missingDueDate) {
                        Text(
                            text = "تاریخ سررسید را انتخاب کنید یا بدهی را مستمر کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val total = parsedTotal ?: return@TextButton
                    onSave(
                        title.trim(),
                        creditor.trim().takeIf { it.isNotEmpty() },
                        kind,
                        if (kind == DebtKind.BANK) accountId else null,
                        total,
                        parsedPaid ?: 0L,
                        isContinuous,
                        if (isContinuous) null else dueDate,
                        if (kind == DebtKind.BANK && accountId != null) autoLinkSms else false,
                    )
                },
                enabled = canSave,
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = dueDate ?: JalaliDate.today(),
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dueDate = picked
                showDatePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtAccountSelector(
    accounts: List<Account>,
    selectedId: Long?,
    label: String,
    noneLabel: String?,
    onSelected: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.id == selectedId }
    val value = selected?.let {
        "${it.bankName} • ${BidiText.isolate(it.maskedCardOrAccount())}"
    } ?: (noneLabel ?: "انتخاب حساب")

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = selected?.let { account ->
                {
                    BankLogoSmall(
                        bankName = account.bankName,
                        colorHex = account.colorHex,
                    )
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (noneLabel != null) {
                DropdownMenuItem(
                    text = { Text(noneLabel) },
                    onClick = {
                        onSelected(null)
                        expanded = false
                    },
                )
            }
            accounts.forEach { account ->
                DropdownMenuItem(
                    leadingIcon = {
                        BankLogoSmall(
                            bankName = account.bankName,
                            colorHex = account.colorHex,
                        )
                    },
                    text = {
                        Column {
                            Text(account.bankName)
                            Text(
                                text = BidiText.isolate(account.maskedCardOrAccount()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    onClick = {
                        onSelected(account.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DebtReminderCard() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(debtReminderNotificationsEnabled(context)) }

    LifecycleResumeEffect(Unit) {
        enabled = debtReminderNotificationsEnabled(context)
        onPauseOrDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        enabled = granted && debtReminderNotificationsEnabled(context)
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
                    text = if (enabled) "یادآور بدهی فعال است" else "یادآور بدهی",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (enabled) {
                        "سه روز مانده به سررسید هر بدهی سررسیددار، یک اعلان محلی بدون مبلغ " +
                            "می‌گیرید؛ بدهی‌های مستمر و تسویه‌شده یادآور ندارند."
                    } else {
                        "برای بدهی‌های سررسیددار، سه روز مانده به سررسید و روز سررسید " +
                            "یادآوری محلی بگیرید."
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
                            openDebtNotificationSettings(context)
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

private fun debtReminderNotificationsEnabled(context: Context): Boolean {
    if (needsNotificationPermission(context)) return false
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun openDebtNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
