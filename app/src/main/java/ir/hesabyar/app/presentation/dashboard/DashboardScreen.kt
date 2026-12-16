package ir.hesabyar.app.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.MAX_ACCOUNTS
import ir.hesabyar.app.domain.analytics.MonthSeries
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.presentation.components.AddAccountCard
import ir.hesabyar.app.presentation.components.BankCard
import ir.hesabyar.app.presentation.components.BucketDonut
import ir.hesabyar.app.presentation.components.BudgetProgressBar
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.components.ThemeModeButton
import ir.hesabyar.app.presentation.components.TransactionRow
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.expenseColor
import ir.hesabyar.app.presentation.theme.incomeColor
import ir.hesabyar.app.presentation.theme.privateDigits
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.presentation.transactions.AddTransactionSheet
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits

@Composable
fun DashboardScreen(
    onNavigateToAccounts: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    onNavigateToSavingsGoals: () -> Unit,
    onNavigateToDebts: () -> Unit,
    onNavigateToInsights: () -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddTransaction by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTransaction = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("ثبت تراکنش") },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                DashboardHeader(
                    userName = state.userName,
                    monthLabel = state.monthLabel,
                    themeMode = state.themeMode,
                    canGoNextMonth = state.canGoNextMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onCycleTheme = viewModel::cycleThemeMode,
                )
            }

            item {
                NetWorthCard(
                    balanceRials = state.balanceRials,
                    balanceCaption = state.balanceCaption,
                    activeAccountCount = state.activeAccountCount,
                    monthlyIncomeRials = state.monthlyIncomeRials,
                    monthlyExpenseRials = state.monthlyExpenseRials,
                    privacyMode = state.privacyMode,
                    accounts = state.accounts.filter { it.isActive },
                    selectedAccountId = state.selectedAccountId,
                    onTogglePrivacy = viewModel::togglePrivacyMode,
                    onSelectAccount = viewModel::selectAccount,
                )
            }

            item {
                BudgetCard(state = state, onClick = onNavigateToBudgets)
            }

            item {
                SavingsCard(state = state, onClick = onNavigateToSavingsGoals)
            }

            item {
                DebtsCard(state = state, onClick = onNavigateToDebts)
            }

            item {
                AnalyticsCard(state = state, onOpenInsights = onNavigateToInsights)
            }

            item {
                SectionHeader(
                    title = "کارت‌های من",
                    actionText = "مدیریت",
                    onAction = onNavigateToAccounts,
                )
            }

            item {
                AccountCarousel(
                    accounts = state.accounts,
                    onAccountClick = { account -> onEditAccount(account.id) },
                    onAddAccount = onAddAccount,
                )
            }

            item {
                SectionHeader(
                    title = "تراکنش‌های اخیر",
                    actionText = "مشاهده همه",
                    onAction = onNavigateToTransactions,
                )
            }

            if (state.recentTransactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "هنوز تراکنشی ثبت نشده",
                        subtitle = "با دکمه «ثبت تراکنش» اولین درآمد یا هزینه خود را ثبت کنید.",
                        actionText = "ثبت تراکنش",
                        onAction = { showAddTransaction = true },
                    )
                }
            } else {
                items(state.recentTransactions, key = { it.id }) { transaction ->
                    TransactionRow(
                        transaction = transaction,
                        onClick = { onOpenTransaction(transaction.id) },
                    )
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
private fun DashboardHeader(
    userName: String,
    monthLabel: String,
    themeMode: AppThemeMode,
    canGoNextMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCycleTheme: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = userName.trim()
                        .takeIf { it.isNotEmpty() }
                        ?.let { "سلام، $it" }
                        ?: "حساب‌یار",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "امروز ${JalaliDate.today().formatWeekdayDayMonth()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ThemeModeButton(mode = themeMode, onClick = onCycleTheme)
        }
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = "ماه قبل",
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                IconButton(onClick = onNextMonth, enabled = canGoNextMonth) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        contentDescription = "ماه بعد",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NetWorthCard(
    balanceRials: Long,
    balanceCaption: String,
    activeAccountCount: Int,
    monthlyIncomeRials: Long,
    monthlyExpenseRials: Long,
    privacyMode: Boolean,
    accounts: List<Account>,
    selectedAccountId: Long?,
    onTogglePrivacy: () -> Unit,
    onSelectAccount: (Long?) -> Unit,
) {
    val amountUnit = LocalAmountUnit.current
    val gradient = remember {
        Brush.linearGradient(
            listOf(Color(0xFF00695C), Color(0xFF003E38)),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(gradient)
            .padding(20.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = balanceCaption,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (privacyMode) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (privacyMode) "نمایش مبالغ" else "مخفی کردن مبالغ",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                AccountSelectorButton(
                    accounts = accounts,
                    selectedAccountId = selectedAccountId,
                    onSelect = onSelectAccount,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = privateMoney(balanceRials, amountUnit),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$activeAccountCount حساب فعال",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                MonthFigure(
                    title = "درآمد این ماه",
                    amountRials = monthlyIncomeRials,
                    iconTint = Color(0xFFB9F6CA),
                    sign = "+",
                    icon = Icons.Outlined.ArrowDownward,
                    amountUnit = amountUnit,
                )
                MonthFigure(
                    title = "هزینه این ماه",
                    amountRials = monthlyExpenseRials,
                    iconTint = Color(0xFFFFCDD2),
                    sign = "−",
                    icon = Icons.Outlined.ArrowUpward,
                    amountUnit = amountUnit,
                )
            }
        }
    }
}

@Composable
private fun AccountSelectorButton(
    accounts: List<Account>,
    selectedAccountId: Long?,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = accounts.firstOrNull { it.id == selectedAccountId }?.cardLabel() ?: "همه کارت‌ها"
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = "انتخاب کارت",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("همه کارت‌ها") },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
            )
            accounts.forEach { account ->
                DropdownMenuItem(
                    text = { Text(account.cardLabel()) },
                    onClick = {
                        onSelect(account.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun MonthFigure(
    title: String,
    amountRials: Long,
    iconTint: Color,
    sign: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    amountUnit: AmountUnit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
            )
        }
        Text(
            text = "$sign ${privateMoney(amountRials, amountUnit)}",
            style = MaterialTheme.typography.titleSmall,
            color = iconTint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BudgetCard(state: DashboardUiState, onClick: () -> Unit) {
    val summary = state.budgetSummary
    val unit = state.amountUnit
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.isCurrentMonth) {
                        "بودجه این ماه"
                    } else {
                        "بودجه ${state.monthLabel}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (summary.hasBudgets) "مدیریت" else "تعیین بودجه",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (!summary.hasBudgets) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.selectedAccountId != null) {
                            "برای همین حساب سقف ماهانه تعیین کنید تا پیش از تمام شدن پول خبردار شوید."
                        } else {
                            "برای هر حساب سقف ماهانه تعیین کنید تا پیش از تمام شدن پول خبردار شوید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                return@Column
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${privateDigits(summary.totalSpentRials, unit)} از " +
                        privateMoney(summary.totalBudgetRials, unit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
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
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(
                fraction = if (summary.totalBudgetRials <= 0L) {
                    0f
                } else {
                    (summary.totalSpentRials.toDouble() / summary.totalBudgetRials.toDouble()).toFloat()
                },
                overBudget = summary.isOverBudget,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (summary.isOverBudget) {
                    "بیش از بودجه: ${privateMoney(-summary.remainingRials, unit)}"
                } else {
                    "باقی‌مانده: ${privateMoney(summary.remainingRials, unit)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (summary.isOverBudget) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )

            Spacer(Modifier.height(10.dp))
            summary.rows.take(3).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.tag ?: "${row.bankName} • ${PersianDigits.toPersian(row.lastFour)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${PersianDigits.toPersian(row.usedPercent)}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.isOverBudget) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            if (summary.rows.size > 3) {
                Text(
                    text = "و ${PersianDigits.toPersian(summary.rows.size - 3)} حساب دیگر",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SavingsCard(state: DashboardUiState, onClick: () -> Unit) {
    val summary = state.savingsSummary
    val unit = state.amountUnit
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "قلک پس‌انداز",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = if (summary.hasGoals) "مدیریت" else "ساخت قلک",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (!summary.hasGoals) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "هنوز قلکی نساخته‌اید. برای هدف‌هایتان مبلغ و مهلت بگذارید تا هر هفته " +
                        "بدانید چقدر باید کنار بگذارید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "${privateDigits(summary.totalSavedRials, unit)} از " +
                    privateMoney(summary.totalTargetRials, unit),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(fraction = summary.progressFraction, overBudget = false)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (summary.remainingRials <= 0L) {
                        "همهٔ هدف‌ها کامل شده‌اند"
                    } else {
                        "باقی‌مانده: ${privateMoney(summary.remainingRials, unit)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.progressPercent)}٪",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun DebtsCard(state: DashboardUiState, onClick: () -> Unit) {
    val summary = state.debtSummary
    val unit = state.amountUnit
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CreditScore,
                        contentDescription = null,
                        tint = if (summary.overdueCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "بدهی‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = if (summary.hasDebts) "مدیریت" else "ثبت بدهی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (!summary.hasDebts) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "هنوز بدهی‌ای ثبت نکرده‌اید. بدهی‌های بانکی، قرض‌ها یا بدهی‌های مستمر را " +
                        "ثبت کنید تا باقی‌مانده و سررسیدشان را ببینید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "باقی‌ماندهٔ بدهی‌ها",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = privateMoney(summary.remainingRials, unit),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.overdueCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${PersianDigits.toPersian(summary.activeCount)} بدهی فعال",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(fraction = summary.progressFraction, overBudget = false)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (summary.overdueCount > 0) {
                        "${PersianDigits.toPersian(summary.overdueCount)} بدهی سررسید گذشته"
                    } else if (summary.activeCount == 0) {
                        "همهٔ بدهی‌ها تسویه شده‌اند"
                    } else {
                        "پرداخت‌شده: ${PersianDigits.toPersian(summary.paidPercent)}٪"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (summary.overdueCount > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (summary.overdueCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                )
                Text(
                    text = "${privateDigits(summary.paidRials, unit)} از " +
                        privateMoney(summary.totalRials, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AnalyticsCard(state: DashboardUiState, onOpenInsights: () -> Unit) {
    val unit = state.amountUnit
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "تحلیل ${state.monthLabel}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))

            if (state.bucketSplits.none { it.recordedRials > 0L }) {
                Text(
                    text = "هنوز مبلغی در سه سهم این ماه ثبت نشده است. با دکمهٔ «تحلیل ۵۰/۳۰/۲۰» " +
                        "در همین پایین، نیازها، خواسته‌ها و پس‌انداز را ثبت کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                BucketDonut(
                    splits = state.bucketSplits,
                    incomeRials = state.monthlyIncomeRials,
                    unit = unit,
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "درآمد و هزینه ۶ ماه اخیر",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            MonthlyBars(series = state.monthSeries)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ChartLegendDot(color = incomeColor, label = "درآمد")
                ChartLegendDot(color = expenseColor, label = "هزینه")
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onOpenInsights,
                modifier = Modifier.align(Alignment.End),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Insights,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("تحلیل ۵۰/۳۰/۲۰")
            }
        }
    }
}

@Composable
private fun MonthlyBars(series: List<MonthSeries>) {
    val maxValue = maxOf(
        series.maxOfOrNull { maxOf(it.incomeRials, it.expenseRials) } ?: 0L,
        1L,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        series.forEach { month ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.height(92.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    ChartBar(
                        fraction = month.incomeRials.toFloat() / maxValue.toFloat(),
                        color = incomeColor,
                    )
                    ChartBar(
                        fraction = month.expenseRials.toFloat() / maxValue.toFloat(),
                        color = expenseColor,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = month.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ChartBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .width(8.dp)
            .fillMaxHeight(fraction.coerceIn(0f, 1f))
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(color),
    )
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AccountCarousel(
    accounts: List<Account>,
    onAccountClick: (Account) -> Unit,
    onAddAccount: () -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(accounts, key = { it.id }) { account ->
            BankCard(account = account, onClick = { onAccountClick(account) })
        }
        if (accounts.size < MAX_ACCOUNTS) {
            item(key = "add-account") {
                AddAccountCard(onClick = onAddAccount)
            }
        }
    }
}
