package ir.hesabyar.app.presentation.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.TransactionDayHeader
import ir.hesabyar.app.presentation.components.TransactionRow
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.expenseColor
import ir.hesabyar.app.presentation.theme.incomeColor
import ir.hesabyar.app.presentation.theme.privateDigits
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onAddAccount: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddTransaction by rememberSaveable { mutableStateOf(false) }
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = background,
        topBar = {
            AppTopBar(
                title = "تراکنش‌ها",
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                iconAccent = AppAccents.Violet
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTransaction = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("ثبت تراکنش", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        val isPureBlack = background == Color.Black
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    if (isPureBlack) {
                        Brush.verticalGradient(colors = listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(primary.copy(alpha = 0.07f), background)
                        )
                    }
                ),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surface,
                    tonalElevation = if (isPureBlack) 0.dp else 1.dp,
                    border = BorderStroke(
                        width = if (isPureBlack) 1.5.dp else 1.25.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = viewModel::previousPeriod,
                            enabled = state.scope != TransactionScope.ALL
                        ) {
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = "دوره قبل",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = state.periodLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = viewModel::nextPeriod,
                            enabled = state.scope != TransactionScope.ALL && state.canGoNext
                        ) {
                            Icon(
                                Icons.Outlined.ChevronLeft,
                                contentDescription = "دوره بعد",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionScope.entries.forEach { scope ->
                        FilterChip(
                            selected = state.scope == scope,
                            onClick = { viewModel.setScope(scope) },
                            label = { Text(scope.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = scopeIcon(scope),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedAccountId == null,
                            onClick = { viewModel.setAccount(null) },
                            label = { Text("همه کارت‌ها") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.CreditCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                    items(state.accounts, key = { it.id }) { account ->
                        FilterChip(
                            selected = state.selectedAccountId == account.id,
                            onClick = { viewModel.setAccount(account.id) },
                            label = { Text(account.cardLabel()) },
                            leadingIcon = {
                                BankLogo(
                                    bankName = account.bankName,
                                    colorHex = account.colorHex,
                                    size = 20.dp
                                )
                            }
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.OutlinedTextField(
                        colors = ir.hesabyar.app.presentation.theme.appTextFieldColors(),
                        value = state.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text("جستجو در توضیحات، مبلغ، دسته‌بندی یا شماره پیگیری…") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Outlined.Search,
                                contentDescription = "جستجو",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Outlined.Close,
                                        contentDescription = "پاک کردن جستجو",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val filterListState = androidx.compose.foundation.lazy.rememberLazyListState()
                    ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = filterListState) {
                        LazyRow(
                            state = filterListState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = state.onlyWithReceipt,
                                    onClick = viewModel::toggleOnlyWithReceipt,
                                    label = { Text("فقط رسیددار") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = state.onlyWithTrackingCode,
                                    onClick = viewModel::toggleOnlyWithTrackingCode,
                                    label = { Text("فقط دارای شماره پیگیری") }
                                )
                            }
                            if (state.onlyWithReceipt || state.onlyWithTrackingCode || state.searchQuery.isNotBlank()) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = viewModel::clearExtraFilters,
                                        label = { Text("پاک کردن فیلترها") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryCard(
                        title = "جمع درآمد",
                        amountRials = state.incomeRials,
                        unit = state.amountUnit,
                        color = incomeColor,
                        icon = Icons.Outlined.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "جمع هزینه",
                        amountRials = state.expenseRials,
                        unit = state.amountUnit,
                        color = expenseColor,
                        icon = Icons.Outlined.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransactionFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.filter == filter,
                            onClick = { viewModel.setFilter(filter) },
                            label = { Text(filter.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = filterIcon(filter),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${PersianDigits.toPersian(state.totalCount)} تراکنش",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (state.sections.isEmpty() && !state.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = "تراکنشی پیدا نشد",
                        subtitle = "با دکمه + اولین درآمد یا هزینه خود را ثبت کنید."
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
                            onClick = { onOpenTransaction(transaction.id) }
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
            }
        )
    }
}

private fun scopeIcon(scope: TransactionScope): ImageVector = when (scope) {
    TransactionScope.MONTH -> Icons.Outlined.CalendarMonth
    TransactionScope.YEAR -> Icons.Outlined.DateRange
    TransactionScope.ALL -> Icons.Outlined.AllInclusive
}

private fun filterIcon(filter: TransactionFilter): ImageVector = when (filter) {
    TransactionFilter.ALL -> Icons.Outlined.FilterList
    TransactionFilter.INCOME -> Icons.Outlined.ArrowDownward
    TransactionFilter.EXPENSE -> Icons.Outlined.ArrowUpward
}

@Composable
private fun SummaryCard(
    title: String,
    amountRials: Long,
    unit: AmountUnit,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(
                icon = icon,
                size = 34.dp,
                containerColor = color.copy(alpha = 0.18f),
                contentColor = color
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = privateMoney(amountRials, unit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}
