package ir.hesabyar.app.presentation.budgets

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
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.analytics.CategoryBudgetStatus
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BudgetProgressBar
import ir.hesabyar.app.presentation.components.CategoryIcons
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
    val categoryId: Long,
    val name: String,
    val budgetRials: Long?,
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
                item { BudgetSummaryCard(state = state) }

                if (state.summary.rows.isNotEmpty()) {
                    item { SectionHeader(title = "دسته‌های بودجه‌دار") }
                    items(state.summary.rows, key = { "budget-${it.categoryId}" }) { row ->
                        BudgetedRow(
                            row = row,
                            unit = state.amountUnit,
                            onClick = {
                                editing = BudgetEditTarget(row.categoryId, row.name, row.budgetRials)
                            },
                        )
                    }
                }

                if (state.unbudgeted.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (state.summary.rows.isEmpty()) {
                                "دسته‌های هزینه"
                            } else {
                                "دسته‌های بدون بودجه"
                            },
                        )
                    }
                    items(state.unbudgeted, key = { "free-${it.id}" }) { row ->
                        UnbudgetedRow(
                            row = row,
                            unit = state.amountUnit,
                            onClick = {
                                editing = BudgetEditTarget(row.id, row.name, null)
                            },
                        )
                    }
                }

                item {
                    Text(
                        text = "بودجه فقط هزینه‌های دسته‌بندی‌شدهٔ همین ماه را می‌سنجد؛ انتقال بین حساب‌ها " +
                            "و هزینه‌های بدون دسته در آن حساب نمی‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    editing?.let { target ->
        BudgetEditDialog(
            target = target,
            unit = state.amountUnit,
            onDismiss = { editing = null },
            onSave = { budgetRials ->
                viewModel.saveBudget(target.categoryId, budgetRials)
                editing = null
            },
        )
    }
}

@Composable
private fun BudgetSummaryCard(state: BudgetsUiState) {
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
                    text = "بودجه این ماه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = state.monthLabel,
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
                        text = "هنوز بودجه‌ای تعیین نکرده‌اید. برای هر دسته یک سقف ماهانه بگذارید تا " +
                            "هزینه‌ها را قبل از تمام شدن پول ببینید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                    text = if (summary.isOverBudget) {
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
        }
    }
}

@Composable
private fun BudgetedRow(
    row: CategoryBudgetStatus,
    unit: AmountUnit,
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
            CategoryAvatar(iconName = row.iconName)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${PersianDigits.toPersian(row.usedPercent)}٪",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (row.isOverBudget) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${privateDigits(row.spentRials, unit)} از ${privateMoney(row.budgetRials, unit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                BudgetProgressBar(
                    fraction = fractionOf(row.spentRials, row.budgetRials),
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
            }
        }
    }
}

@Composable
private fun UnbudgetedRow(
    row: UnbudgetedCategory,
    unit: AmountUnit,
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
            CategoryAvatar(iconName = row.iconName)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "این ماه: ${privateMoney(row.spentRials, unit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "تعیین بودجه",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CategoryAvatar(iconName: String?) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = CategoryIcons.iconFor(iconName),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun fractionOf(spent: Long, budget: Long): Float =
    if (budget <= 0L) 0f else (spent.toDouble() / budget.toDouble()).toFloat()

@Composable
private fun BudgetEditDialog(
    target: BudgetEditTarget,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onSave: (Long?) -> Unit,
) {
    var input by rememberSaveable(target.categoryId) {
        mutableStateOf(target.budgetRials?.let { UiMoney.inputValue(it, unit) } ?: "")
    }
    val parsed = MoneyFormatter.parseToRials(input, unit)
    val invalid = input.isNotBlank() && (parsed == null || parsed <= 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بودجه «${target.name}»") },
        text = {
            Column {
                Text(
                    text = "سقف هزینهٔ ماهانهٔ این دسته. هر ماه دوباره اعمال می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            else -> Text("خالی بگذارید تا بودجه‌ای برای این دسته نباشد.")
                        }
                    },
                )
                if (target.budgetRials != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { onSave(null) }) {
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
                onClick = { onSave(parsed?.takeIf { it > 0L }) },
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
