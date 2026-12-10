package ir.hesabyar.app.presentation.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.TransactionDayHeader
import ir.hesabyar.app.presentation.components.TransactionRow
import ir.hesabyar.app.presentation.theme.expenseColor
import ir.hesabyar.app.presentation.theme.incomeColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onAddAccount: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddTransaction by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("تراکنش‌ها", fontWeight = FontWeight.Bold) })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddTransaction = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "ثبت تراکنش")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (state.showAllMonths) {
                        Text(
                            text = "همه تراکنش‌ها",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    } else {
                        IconButton(onClick = viewModel::previousMonth) {
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = "ماه قبل",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = state.monthLabel,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(
                            onClick = viewModel::nextMonth,
                            enabled = state.canGoNextMonth,
                        ) {
                            Icon(
                                Icons.Outlined.ChevronLeft,
                                contentDescription = "ماه بعد",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    TextButton(onClick = viewModel::toggleAllMonths) {
                        Text(if (state.showAllMonths) "نمایش ماهانه" else "همه ماه‌ها")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryCard(
                        title = "جمع درآمد",
                        amountRials = state.incomeRials,
                        unit = state.amountUnit,
                        color = incomeColor,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryCard(
                        title = "جمع هزینه",
                        amountRials = state.expenseRials,
                        unit = state.amountUnit,
                        color = expenseColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransactionFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.filter == filter,
                            onClick = { viewModel.setFilter(filter) },
                            label = { Text(filter.label) },
                        )
                    }
                    Text(
                        text = "${PersianDigits.toPersian(state.totalCount)} تراکنش",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            if (state.sections.isEmpty() && !state.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "تراکنشی پیدا نشد",
                        subtitle = "با دکمه + اولین درآمد یا هزینه خود را ثبت کنید.",
                    )
                }
            } else {
                state.sections.forEach { section ->
                    item(key = "header-${section.title}") {
                        TransactionDayHeader(title = section.title)
                    }
                    items(section.transactions, key = { it.id }) { transaction ->
                        TransactionRow(
                            transaction = transaction,
                            showDate = false,
                            onClick = { onOpenTransaction(transaction.id) },
                        )
                    }
                }
            }
        }
    }

    if (showAddTransaction) {
        AddTransactionSheet(
            onDismiss = { showAddTransaction = false },
            onSaved = { showAddTransaction = false },
            onAddAccountRequested = {
                showAddTransaction = false
                onAddAccount()
            },
        )
    }
}

@Composable
private fun SummaryCard(
    title: String,
    amountRials: Long,
    unit: AmountUnit,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = privateMoney(amountRials, unit),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
        }
    }
}
