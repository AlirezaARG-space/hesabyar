package ir.hesabyar.app.presentation.transactions

import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.components.maskedCardOrAccount
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.components.CategoryBadge
import ir.hesabyar.app.presentation.components.AppTopBar
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankLogoSmall
import ir.hesabyar.app.presentation.components.CategoryIcons
import ir.hesabyar.app.presentation.components.JalaliDatePickerDialog
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.expenseColor
import ir.hesabyar.app.presentation.theme.incomeColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.presentation.theme.transferColor
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.PersianTime
import ir.hesabyar.app.util.UiMoney
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    onBack: () -> Unit,
    viewModel: TransactionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showDebtPicker by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    LaunchedEffect(state.linkMessage) {
        if (state.linkMessage != null) {
            delay(3_000)
            viewModel.clearLinkMessage()
        }
    }

    LaunchedEffect(state.categoryMessage) {
        val message = state.categoryMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
        )
        viewModel.clearCategoryMessage()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = if (state.isEditing) "ویرایش تراکنش" else "جزئیات تراکنش",
                icon = if (state.isEditing) Icons.Outlined.Edit else Icons.Outlined.ReceiptLong,
                iconAccent = AppAccents.Teal,
                onBack = onBack,
                actions = {
                    if (!state.isEditing && state.transaction != null) {
                        IconButton(onClick = viewModel::startEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = "ویرایش")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "حذف")
                        }
                    }
                },
            )
        },
    ) { padding ->
        val transaction = state.transaction
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }

                transaction == null -> {
                    Text(
                        text = "این تراکنش پیدا نشد؛ ممکن است حذف شده باشد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                state.isEditing -> {
                    EditTransactionForm(
                        state = state,
                        viewModel = viewModel,
                        onPickDate = { showDatePicker = true },
                    )
                }

                else -> {
                    TransactionSummaryCard(transaction = transaction)
                    if (transaction.type == TransactionType.INTERNAL_TRANSFER) {
                        TransferCategoryNote()
                    } else {
                        val suggestedCategory = if (transaction.categoryId == null) {
                            state.categories.firstOrNull {
                                it.id == transaction.suggestedCategoryId &&
                                    it.type == transaction.type
                            }
                        } else {
                            null
                        }
                        QuickCategoryCard(
                            transaction = transaction,
                            suggestedCategory = suggestedCategory,
                            isSaving = state.isSaving,
                            onClick = viewModel::openCategoryPicker,
                        )
                    }
                    if (transaction.type == TransactionType.EXPENSE) {
                        LinkedDebtCard(
                            transaction = transaction,
                            debts = state.debts,
                            onPick = { showDebtPicker = true },
                            onUnlink = viewModel::unlinkDebt,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::startEdit,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ویرایش")
                        }
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("حذف")
                        }
                    }
                }
            }

            state.error?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            state.linkMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    val pickerTransaction = state.transaction
    if (state.isCategoryPickerOpen &&
        pickerTransaction != null &&
        pickerTransaction.type != TransactionType.INTERNAL_TRANSFER
    ) {
        CategoryPickerSheet(
            transaction = pickerTransaction,
            categories = state.categories,
            recentCategoryIds = state.recentCategoryIds,
            isSaving = state.isSaving,
            error = state.categoryError,
            onSelect = viewModel::setCategory,
            onCreate = viewModel::createCategoryAndSelect,
            onDismiss = viewModel::dismissCategoryPicker,
        )
    }

    if (showDebtPicker && pickerTransaction != null) {
        DebtPickerDialog(
            debts = state.debts.filter { debt ->
                debt.id != pickerTransaction.debtId &&
                    (debt.totalAmountRials - debt.paidAmountRials) > 0L
            },
            changing = pickerTransaction.debtId != null,
            onDismiss = { showDebtPicker = false },
            onSelect = { debtId ->
                viewModel.linkDebt(debtId)
                showDebtPicker = false
            },
        )
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = state.date,
            maxDate = JalaliDate.today(),
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                viewModel.onDateSelected(date)
                showDatePicker = false
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف تراکنش") },
            text = {
                Text(
                    "این تراکنش حذف شود؟ اثر آن روی موجودی حساب نیز برگردانده می‌شود.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete()
                    },
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun TransactionSummaryCard(transaction: Transaction) {
    val unit = LocalAmountUnit.current
    val color = when (transaction.type) {
        TransactionType.INCOME -> incomeColor
        TransactionType.EXPENSE -> expenseColor
        TransactionType.INTERNAL_TRANSFER -> transferColor
    }
    val sign = when (transaction.type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "−"
        TransactionType.INTERNAL_TRANSFER -> ""
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(
                    iconName = transaction.categoryIconName,
                    type = transaction.type,
                    size = 42.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = typeLabel(transaction.type),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val category = transaction.categoryName
                    if (!category.isNullOrBlank()) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "$sign ${privateMoney(transaction.amountRials, unit)}".trim(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            DetailRow(
                "تاریخ",
                JalaliDate.fromEpochMillis(transaction.timestamp).formatShort(),
                Icons.Outlined.CalendarMonth,
            )
            DetailRow("ساعت", PersianTime.format(transaction.timestamp), Icons.Outlined.AccessTime)
            DetailRow(
                "حساب",
                cardLabel(transaction.accountName, transaction.accountLastFour) ?: "—",
                Icons.Outlined.CreditCard,
            )
            if (transaction.type == TransactionType.INTERNAL_TRANSFER) {
                DetailRow(
                    "حساب مقصد",
                    cardLabel(transaction.targetAccountName, transaction.targetAccountLastFour) ?: "—",
                    Icons.Outlined.SwapHoriz,
                )
            }
            if (transaction.type != TransactionType.INTERNAL_TRANSFER) {
                DetailRow(
                    "دسته‌بندی",
                    transaction.categoryName ?: "بدون دسته‌بندی",
                    Icons.Outlined.Category,
                )
            }
            DetailRow(
                "توضیحات",
                transaction.description?.takeIf { it.isNotBlank() } ?: "—",
                Icons.Outlined.Description,
            )
            DetailRow(
                "منبع",
                if (transaction.isManual) "ثبت دستی" else "ثبت خودکار از پیامک بانک",
                if (transaction.isManual) Icons.Outlined.Edit else Icons.Outlined.Sync,
            )
            if (!transaction.isManual) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "پیامک اصلی ذخیره نمی‌شود؛ فقط همین تراکنش نگه داشته شده است.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Opens the category picker and shows which category is currently saved. Choosing a category
 * in the picker saves it immediately, closes the sheet and confirms with a «ثبت شد» snackbar.
 */
@Composable
private fun QuickCategoryCard(
    transaction: Transaction,
    suggestedCategory: Category?,
    isSaving: Boolean,
    onClick: () -> Unit,
) {
    val hasCategory = transaction.categoryId != null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(
                    iconName = transaction.categoryIconName ?: suggestedCategory?.iconName,
                    type = transaction.type,
                    size = 40.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasCategory) "دسته‌بندی" else "دسته‌بندی این تراکنش چیست؟",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = transaction.categoryName ?: "هنوز دسته‌بندی نشده",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasCategory) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (hasCategory) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    if (!hasCategory && suggestedCategory != null) {
                        Text(
                            text = "پیشنهاد از روی پیامک: ${suggestedCategory.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onClick,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("در حال ثبت…")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (hasCategory) "تغییر دسته‌بندی" else "انتخاب دسته‌بندی")
                }
            }
        }
    }
}

/** Explains why an internal transfer between the user's own accounts has no category. */
@Composable
private fun TransferCategoryNote() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "انتقال بین حساب‌های خودت است و دسته‌بندی نمی‌خواهد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Shows which debt this expense is linked to as a repayment, or offers to pick one. Linking
 * increases the debt's paid total by the applied amount (capped at what remained); unlinking
 * releases the same amount. No new transaction or balance change happens here — the expense row
 * itself is the payment.
 */
@Composable
private fun LinkedDebtCard(
    transaction: Transaction,
    debts: List<Debt>,
    onPick: () -> Unit,
    onUnlink: () -> Unit,
) {
    val unit = LocalAmountUnit.current
    val linkedDebtId = transaction.debtId
    val linkedDebt = linkedDebtId?.let { id -> debts.firstOrNull { it.id == id } }
    val otherChoices = debts.filter { debt ->
        debt.id != linkedDebtId && (debt.totalAmountRials - debt.paidAmountRials) > 0L
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CreditScore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "بدهی مرتبط",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (linkedDebtId != null) {
                val debtTitle = linkedDebt?.title ?: "بدهی حذف‌شده"
                Text(
                    text = debtTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val applied = transaction.debtAppliedRials ?: 0L
                val remainingText = linkedDebt?.let { debt ->
                    val remaining = (debt.totalAmountRials - debt.paidAmountRials).coerceAtLeast(0L)
                    " • باقی‌ماندهٔ بدهی: ${privateMoney(remaining, unit)}"
                }.orEmpty()
                Text(
                    text = "این تراکنش بابت بدهی «$debtTitle» ثبت شده و " +
                        "${privateMoney(applied, unit)} از آن کم کرده است$remainingText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPick,
                        enabled = otherChoices.isNotEmpty(),
                    ) {
                        Text("تغییر بدهی")
                    }
                    TextButton(onClick = onUnlink) {
                        Text("حذف ارتباط", color = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                Text(
                    text = "این هزینه هنوز به بدهی‌ای وصل نیست. با وصل‌کردن، مبلغش از باقی‌ماندهٔ " +
                        "بدهی انتخاب‌شده کم می‌شود و تراکنش جدیدی ساخته نمی‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPick,
                    enabled = otherChoices.isNotEmpty(),
                ) {
                    Text("وصل به بدهی")
                }
                if (otherChoices.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "بدهی فعالی برای وصل‌کردن ندارید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtPickerDialog(
    debts: List<Debt>,
    changing: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
) {
    val unit = LocalAmountUnit.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (changing) "تغییر بدهی" else "وصل به بدهی") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (debts.isEmpty()) {
                    Text(
                        text = "بدهی فعال دیگری برای انتخاب نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    debts.forEach { debt ->
                        val remaining = (debt.totalAmountRials - debt.paidAmountRials)
                            .coerceAtLeast(0L)
                        Surface(
                            onClick = { onSelect(debt.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = debt.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "باقی‌ماندهٔ بدهی: ${privateMoney(remaining, unit)}",
                                    style = MaterialTheme.typography.labelSmall,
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
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String, icon: ImageVector? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Row(
            modifier = Modifier.width(112.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionForm(
    state: TransactionDetailUiState,
    viewModel: TransactionDetailViewModel,
    onPickDate: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.type == TransactionType.EXPENSE,
            onClick = { viewModel.onTypeChange(TransactionType.EXPENSE) },
            label = { Text("هزینه") },
        )
        FilterChip(
            selected = state.type == TransactionType.INCOME,
            onClick = { viewModel.onTypeChange(TransactionType.INCOME) },
            label = { Text("درآمد") },
        )
        FilterChip(
            selected = state.isTransfer,
            onClick = { viewModel.onTypeChange(TransactionType.INTERNAL_TRANSFER) },
            label = { Text("انتقال") },
        )
    }

    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.amountInput,
        onValueChange = viewModel::onAmountChange,
        label = { Text("مبلغ") },
        suffix = { Text(state.amountUnit.labelFa) },
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall,
        visualTransformation = ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = {
            val rials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
            if (rials != null && rials > 0L) {
                AmountWordsPreview(amountRials = rials, unit = state.amountUnit)
            } else {
                Text("مبلغ را به ${state.amountUnit.labelFa} وارد کنید.")
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )

    AccountDropdown(
        label = if (state.isTransfer) "از حساب" else "حساب",
        accounts = state.accounts,
        selectedId = state.selectedAccountId,
        excludeId = null,
        onSelected = viewModel::onAccountSelected,
    )
    if (state.isTransfer) {
        AccountDropdown(
            label = "به حساب",
            accounts = state.accounts,
            selectedId = state.targetAccountId,
            excludeId = state.selectedAccountId,
            onSelected = viewModel::onTargetAccountSelected,
        )
        val amountRials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
        if (amountRials != null && amountRials > state.sourceAvailableRials) {
            Text(
                text = "موجودی یا اعتبار حساب مبدأ برای این انتقال کافی نیست.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (!state.isTransfer) {
        Text(
            text = "دسته‌بندی",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val categories = state.categories.filter { it.type == state.type }
        if (categories.isEmpty()) {
            Text(
                text = "دسته‌بندی‌ای برای این نوع وجود ندارد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = state.selectedCategoryId == category.id,
                        onClick = { viewModel.onCategorySelected(category.id) },
                        label = { Text(category.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = CategoryIcons.iconFor(category.iconName),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }
    }

    OutlinedButton(onClick = onPickDate, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("تاریخ: ${state.date.formatShort()}")
    }

    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.note,
        onValueChange = viewModel::onNoteChange,
        label = { Text("توضیحات (اختیاری)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = viewModel::cancelEdit,
            modifier = Modifier.weight(1f),
        ) { Text("انصراف") }
        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            modifier = Modifier.weight(1f),
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("ذخیره تغییرات")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDropdown(
    label: String,
    accounts: List<Account>,
    selectedId: Long?,
    excludeId: Long?,
    onSelected: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.id == selectedId }
    val value = selected?.let {
        "${it.bankName} • ${BidiText.isolate(it.maskedCardOrAccount())}"
    } ?: "انتخاب حساب"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = selected?.let { account ->
                { BankLogoSmall(bankName = account.bankName, colorHex = account.colorHex) }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            accounts.filter { it.isActive && it.id != excludeId }.forEach { account ->
                DropdownMenuItem(
                    leadingIcon = {
                        BankLogoSmall(bankName = account.bankName, colorHex = account.colorHex)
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

private fun typeLabel(type: TransactionType): String = when (type) {
    TransactionType.INCOME -> "درآمد"
    TransactionType.EXPENSE -> "هزینه"
    TransactionType.INTERNAL_TRANSFER -> "انتقال بین حساب‌ها"
}
