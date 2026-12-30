package ir.hesabyar.app.presentation.savings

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.BudgetProgressBar
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.JalaliDatePickerDialog
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.privateDigits
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation
import ir.hesabyar.app.util.UiMoney
import kotlinx.coroutines.flow.collectLatest

private data class GoalEditTarget(
    val id: Long = 0L,
    val title: String = "",
    val targetRials: Long? = null,
    val currentRials: Long = 0L,
    val deadline: JalaliDate? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(onBack: () -> Unit, viewModel: SavingsGoalsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<GoalEditTarget?>(null) }
    var deleting by remember { mutableStateOf<SavingsGoalRow?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "قلک پس‌انداز",
                icon = Icons.Outlined.Savings,
                iconAccent = AppAccents.Emerald,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = GoalEditTarget() }) {
                Icon(Icons.Outlined.Add, contentDescription = "ساخت قلک")
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.summary.hasGoals) {
                    item { SavingsSummaryCard(state) }
                    item { SectionHeader(title = "قلک‌های من") }
                    items(state.goals, key = { it.id }) { row ->
                        SavingsGoalCard(
                            row = row,
                            unit = state.amountUnit,
                            onClick = {
                                editing = GoalEditTarget(
                                    id = row.id,
                                    title = row.title,
                                    targetRials = row.targetRials,
                                    currentRials = row.currentRials,
                                    deadline = row.deadline
                                )
                            },
                            onDelete = { deleting = row },
                            onAdd = { amount -> viewModel.addContribution(row.id, amount) }
                        )
                    }
                } else {
                    item {
                        EmptyState(
                            icon = Icons.Outlined.Savings,
                            title = "هنوز قلکی نساخته‌اید",
                            subtitle = "برای هر هدف — سفر، خرید یا پس‌انداز اضطراری — یک مبلغ هدف و " +
                                "در صورت تمایل یک مهلت تعیین کنید تا هر هفته بدانید چقدر کنار بگذارید.",
                            actionText = "ساخت قلک",
                            onAction = { editing = GoalEditTarget() }
                        )
                    }
                }

                item {
                    Text(
                        text = "مبلغ پس‌انداز را دستی به‌روز می‌کنید. پیشنهاد هفتگی از باقی‌ماندهٔ هدف " +
                            "تقسیم بر هفته‌های باقی‌مانده تا مهلت به‌دست می‌آید و همیشه رو به بالا " +
                            "گرد می‌شود تا کم نیاید. قلک به تراکنش‌ها وصل نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    editing?.let { target ->
        GoalEditDialog(
            target = target,
            unit = state.amountUnit,
            onDismiss = { editing = null },
            onSave = { title, targetRials, currentRials, deadline ->
                viewModel.saveGoal(target.id, title, targetRials, currentRials, deadline)
                editing = null
            }
        )
    }

    deleting?.let { row ->
        AlertDialog(
            modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
            onDismissRequest = { deleting = null },
            title = { Text("حذف قلک") },
            text = { Text("قلک «${row.title}» حذف شود؟ این کار قابل بازگشت نیست.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteGoal(row.id)
                        deleting = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun SavingsSummaryCard(state: SavingsGoalsUiState) {
    val unit = state.amountUnit
    val summary = state.summary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "جمع قلک‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.goalCount)} هدف",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "${privateDigits(summary.totalSavedRials, unit)} از " +
                    privateMoney(summary.totalTargetRials, unit),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(fraction = summary.progressFraction, overBudget = false)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (summary.remainingRials <= 0L) {
                        "همهٔ هدف‌ها کامل شده‌اند"
                    } else {
                        "باقی‌مانده تا هدف‌ها: ${privateMoney(summary.remainingRials, unit)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.progressPercent)}٪",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SavingsGoalCard(
    row: SavingsGoalRow,
    unit: AmountUnit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onAdd: (Long) -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Savings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "حذف ${row.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "${privateDigits(row.currentRials, unit)} از " +
                    privateMoney(row.targetRials, unit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            BudgetProgressBar(fraction = row.progressFraction, overBudget = false)
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        row.isComplete -> "هدف کامل شد."
                        row.isOverdue -> "مهلت گذشته؛ ${privateMoney(row.remainingRials, unit)} مانده"
                        else -> "باقی‌مانده: ${privateMoney(row.remainingRials, unit)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (row.isOverdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${PersianDigits.toPersian(row.progressPercent)}٪",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (row.isComplete) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (row.hasDeadline) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = buildString {
                            append("مهلت: ")
                            append(row.deadline?.formatShort().orEmpty())
                            row.daysLeft?.let { days ->
                                append(" • ")
                                append(
                                    when {
                                        days > 0L -> "${PersianDigits.toPersian(days)} روز مانده"
                                        days == 0L -> "مهلت امروز است"
                                        else -> "${PersianDigits.toPersian(-days)} روز گذشته"
                                    }
                                )
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.isOverdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            row.weeklySuggestionRials?.let { suggestion ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "پیشنهاد هفتگی: ${privateMoney(suggestion, unit)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            AddToGoalRow(goalId = row.id, unit = unit, onAdd = onAdd)
        }
    }
}

/**
 * Quick top-ups for a goal. The two chips add fixed presets — 100,000 and 1,000,000 Toman — shown
 * in the active unit; the free-form field accepts any amount and the same add button. Everything
 * goes through [onAdd], which adds the amount on top of the goal's current savings.
 */
@Composable
private fun AddToGoalRow(goalId: Long, unit: AmountUnit, onAdd: (Long) -> Unit) {
    var customInput by rememberSaveable(goalId) { mutableStateOf("") }
    val parsed = MoneyFormatter.parseToRials(customInput, unit)

    HorizontalDivider(Modifier.padding(top = 10.dp, bottom = 8.dp))
    Text(
        text = "افزودن به قلک",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(6.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistChip(
            onClick = { onAdd(QUICK_SMALL_RIALS) },
            label = { Text(quickChipLabel(QUICK_SMALL_RIALS, unit)) }
        )
        AssistChip(
            onClick = { onAdd(QUICK_LARGE_RIALS) },
            label = { Text(quickChipLabel(QUICK_LARGE_RIALS, unit)) }
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = customInput,
            onValueChange = { value ->
                customInput = PersianDigits.normalize(value)
                    .filter { it.isDigit() }
                    .take(15)
            },
            modifier = Modifier.weight(1f),
            label = { Text("مبلغ دلخواه") },
            suffix = { Text(unit.labelFa) },
            singleLine = true,
            visualTransformation = ThousandsSeparatorVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = {
                val amount = parsed
                if (amount != null && amount > 0L) {
                    onAdd(amount)
                    customInput = ""
                }
            },
            enabled = parsed != null && parsed > 0L
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text("افزودن")
        }
    }
}

/** Fixed top-up presets, stored in Rials: 100,000 and 1,000,000 Toman. */
private const val QUICK_SMALL_RIALS = 1_000_000L
private const val QUICK_LARGE_RIALS = 10_000_000L

/**
 * The chip label follows the active unit, so the same preset reads «+۱۰۰,۰۰۰» in Toman and
 * «+۱,۰۰۰,۰۰۰» in Rial (the large preset: «+۱,۰۰۰,۰۰۰» / «+۱۰,۰۰۰,۰۰۰»).
 */
internal fun quickChipLabel(rials: Long, unit: AmountUnit): String =
    "+" + MoneyFormatter.formatRials(rials, unit, withUnit = false)

@Composable
private fun GoalEditDialog(
    target: GoalEditTarget,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onSave: (title: String, targetRials: Long, currentRials: Long, deadline: JalaliDate?) -> Unit
) {
    var title by rememberSaveable(target.id, target.title) { mutableStateOf(target.title) }
    var targetInput by rememberSaveable(target.id, target.title) {
        mutableStateOf(target.targetRials?.let { UiMoney.inputValue(it, unit) } ?: "")
    }
    var currentInput by rememberSaveable(target.id, target.title) {
        mutableStateOf(if (target.currentRials > 0L) UiMoney.inputValue(target.currentRials, unit) else "")
    }
    var deadline by remember(target.id, target.title) { mutableStateOf(target.deadline) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedTarget = MoneyFormatter.parseToRials(targetInput, unit)
    val parsedCurrent = MoneyFormatter.parseToRials(currentInput, unit)
    val targetInvalid = targetInput.isNotBlank() && (parsedTarget == null || parsedTarget <= 0L)
    val currentInvalid = currentInput.isNotBlank() && (parsedCurrent == null || parsedCurrent < 0L)
    val canSave = title.isNotBlank() &&
        parsedTarget != null && parsedTarget > 0L &&
        !targetInvalid && !currentInvalid

    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = {
            Text(if (target.id == 0L) "ساخت قلک" else "ویرایش قلک")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "برای هر هدف یک مبلغ نهایی و مبلغی که تا امروز کنار گذاشته‌اید وارد کنید. " +
                        "مهلت اختیاری است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("نام قلک") },
                    placeholder = { Text("مثلاً سفر شمال") },
                    trailingIcon = {
                        ir.hesabyar.app.presentation.components.VoiceInputButton(
                            currentValue = title,
                            onTextResult = { title = it.take(40) }
                        )
                    },
                    singleLine = true
                )
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = targetInput,
                    onValueChange = { value ->
                        targetInput = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    label = { Text("مبلغ هدف") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    isError = targetInvalid,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            targetInvalid -> Text("مبلغ هدف معتبر نیست.")

                            parsedTarget != null && parsedTarget > 0L -> AmountWordsPreview(
                                amountRials = parsedTarget,
                                unit = unit
                            )

                            else -> Text("مبلغ نهایی که می‌خواهید پس‌انداز کنید.")
                        }
                    }
                )
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = currentInput,
                    onValueChange = { value ->
                        currentInput = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    label = { Text("تا امروز پس‌انداز کرده‌اید") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    isError = currentInvalid,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            currentInvalid -> Text("مبلغ پس‌انداز معتبر نیست.")

                            parsedCurrent != null && parsedCurrent > 0L -> AmountWordsPreview(
                                amountRials = parsedCurrent,
                                unit = unit
                            )

                            else -> Text("خالی یعنی هنوز چیزی کنار نگذاشته‌اید.")
                        }
                    }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = deadline?.let { "مهلت: ${it.formatShort()}" } ?: "تعیین مهلت"
                        )
                    }
                    if (deadline != null) {
                        TextButton(onClick = { deadline = null }) {
                            Text("حذف مهلت", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        title.trim(),
                        parsedTarget ?: 0L,
                        parsedCurrent ?: 0L,
                        deadline
                    )
                },
                enabled = canSave
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = deadline ?: JalaliDate.today(),
            minDate = JalaliDate.today(),
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                deadline = picked
                showDatePicker = false
            }
        )
    }
}
