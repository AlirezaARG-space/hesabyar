package ir.hesabyar.app.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import ir.hesabyar.app.presentation.components.BankLogoSmall
import ir.hesabyar.app.presentation.components.BucketDonut
import ir.hesabyar.app.presentation.components.BudgetProgressBar
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.components.ThemeModeButton
import ir.hesabyar.app.presentation.components.TransactionRow
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.expenseColor
import ir.hesabyar.app.presentation.theme.incomeColor
import ir.hesabyar.app.presentation.theme.mix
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
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddTransaction by rememberSaveable { mutableStateOf(false) }
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTransaction = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("ثبت تراکنش", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    if (background == Color.Black) {
                        Brush.verticalGradient(colors = listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(primary.copy(alpha = 0.10f), background, background)
                        )
                    }
                )
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        androidx.compose.foundation.layout.WindowInsets.safeDrawing.only(
                            androidx.compose.foundation.layout.WindowInsetsSides.Top +
                                androidx.compose.foundation.layout.WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)
            ) {
                DashboardHeader(
                    userName = state.userName,
                    monthLabel = state.monthLabel,
                    themeMode = state.themeMode,
                    canGoNextMonth = state.canGoNextMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onJumpToDate = viewModel::jumpToDate,
                    onCycleTheme = viewModel::cycleThemeMode
                )
            }

            HorizontalDivider(
                thickness = if (background == Color.Black) 1.dp else 0.75.dp,
                color = if (background == Color.Black) {
                    if (MaterialTheme.colorScheme.outline == Color.White) {
                        Color.White
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    }
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                        onSelectAccount = viewModel::selectAccount
                    )
                }

                item {
                    QuickActionsRow(
                        onNavigateToBudgets = onNavigateToBudgets,
                        onNavigateToSavingsGoals = onNavigateToSavingsGoals,
                        onNavigateToDebts = onNavigateToDebts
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
                        icon = Icons.Outlined.CreditCard,
                        iconAccent = AppAccents.Blue,
                        actionText = "مدیریت",
                        onAction = onNavigateToAccounts
                    )
                }

                item {
                    AccountCarousel(
                        accounts = state.accounts,
                        onAccountClick = { account -> onEditAccount(account.id) },
                        onAddAccount = onAddAccount
                    )
                }

                item {
                    SectionHeader(
                        title = "تراکنش‌های اخیر",
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        iconAccent = AppAccents.Violet,
                        actionText = "مشاهده همه",
                        onAction = onNavigateToTransactions
                    )
                }

                if (state.recentTransactions.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            title = "هنوز تراکنشی ثبت نشده",
                            subtitle = "با دکمه «ثبت تراکنش» اولین درآمد یا هزینه خود را ثبت کنید.",
                            actionText = "ثبت تراکنش",
                            onAction = { showAddTransaction = true }
                        )
                    }
                } else {
                    items(state.recentTransactions, key = { it.id }) { transaction ->
                        TransactionRow(
                            transaction = transaction,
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

@Composable
private fun DashboardHeader(
    userName: String,
    monthLabel: String,
    themeMode: AppThemeMode,
    canGoNextMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToDate: (ir.hesabyar.app.util.JalaliDate) -> Unit = {},
    onCycleTheme: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val cleanName = userName.trim()
    val initial = cleanName.firstOrNull()?.toString()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(primary.mix(Color.White, 0.28f), primary, primary.mix(Color.Black, 0.22f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (initial != null) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = cleanName.takeIf { it.isNotEmpty() }?.let { "سلام، $it" } ?: "حساب‌یار",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "امروز ${JalaliDate.today().formatWeekdayDayMonth()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            ThemeModeButton(mode = themeMode, onClick = onCycleTheme)
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPreviousMonth, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = "ماه قبل",
                        modifier = Modifier.size(18.dp)
                    )
                }
                var showMonthPicker by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(false)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showMonthPicker = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = "انتخاب سریع تاریخ",
                        tint = primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (showMonthPicker) {
                    ir.hesabyar.app.presentation.components.JalaliDatePickerDialog(
                        initialDate = ir.hesabyar.app.util.JalaliDate.today(),
                        maxDate = ir.hesabyar.app.util.JalaliDate.today(),
                        onDismiss = { showMonthPicker = false },
                        onConfirm = { picked ->
                            showMonthPicker = false
                            onJumpToDate(picked)
                        }
                    )
                }
                IconButton(onClick = onNextMonth, enabled = canGoNextMonth, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        contentDescription = "ماه بعد",
                        modifier = Modifier.size(18.dp)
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
    onSelectAccount: (Long?) -> Unit
) {
    val amountUnit = LocalAmountUnit.current
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF009486), Color(0xFF00695C), Color(0xFF003B35)),
            start = Offset.Zero,
            end = Offset(1100f, 700f)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(gradient)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.height * 1.0f,
                center = Offset(size.width * 0.98f, size.height * 0.02f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.height * 0.62f,
                center = Offset(size.width * 0.04f, size.height * 1.02f)
            )
        }
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = balanceCaption,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (privacyMode) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (privacyMode) "نمایش مبالغ" else "مخفی کردن مبالغ",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                AccountSelectorButton(
                    accounts = accounts,
                    selectedAccountId = selectedAccountId,
                    onSelect = onSelectAccount
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = privateMoney(balanceRials, amountUnit),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFB9F6CA))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$activeAccountCount حساب فعال",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FrostedMonthFigure(
                    title = "درآمد این ماه",
                    amountRials = monthlyIncomeRials,
                    tint = Color(0xFFB9F6CA),
                    sign = "+",
                    icon = Icons.Outlined.ArrowDownward,
                    amountUnit = amountUnit,
                    modifier = Modifier.weight(1f)
                )
                FrostedMonthFigure(
                    title = "هزینه این ماه",
                    amountRials = monthlyExpenseRials,
                    tint = Color(0xFFFFCDD2),
                    sign = "−",
                    icon = Icons.Outlined.ArrowUpward,
                    amountUnit = amountUnit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FrostedMonthFigure(
    title: String,
    amountRials: Long,
    tint: Color,
    sign: String,
    icon: ImageVector,
    amountUnit: AmountUnit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$sign ${privateMoney(amountRials, amountUnit)}",
                style = MaterialTheme.typography.titleSmall,
                color = tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionsRow(
    onNavigateToBudgets: () -> Unit,
    onNavigateToSavingsGoals: () -> Unit,
    onNavigateToDebts: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickAction(
            label = "بودجه ماهانه",
            subtitle = "سقف هزینه",
            icon = Icons.Outlined.DonutLarge,
            accent = AppAccents.Amber,
            onClick = onNavigateToBudgets,
            modifier = Modifier.weight(1f)
        )
        QuickAction(
            label = "قلک پس‌انداز",
            subtitle = "هدف‌گذاری",
            icon = Icons.Outlined.Savings,
            accent = AppAccents.Emerald,
            onClick = onNavigateToSavingsGoals,
            modifier = Modifier.weight(1f)
        )
        QuickAction(
            label = "بدهی‌ها",
            subtitle = "اقساط و قرض",
            icon = Icons.Outlined.CreditScore,
            accent = AppAccents.Rose,
            onClick = onNavigateToDebts,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickAction(
    label: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(icon = icon, accent = accent, size = 38.dp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AccountSelectorButton(accounts: List<Account>, selectedAccountId: Long?, onSelect: (Long?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val label = selectedAccount?.cardLabel() ?: "همه کارت‌ها"
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = "انتخاب کارت",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("همه کارت‌ها") },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            accounts.forEach { account ->
                DropdownMenuItem(
                    text = { Text(account.cardLabel()) },
                    leadingIcon = {
                        BankLogoSmall(
                            bankName = account.bankName,
                            colorHex = account.colorHex
                        )
                    },
                    onClick = {
                        onSelect(account.id)
                        expanded = false
                    }
                )
            }
        }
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Icons.Outlined.DonutLarge, accent = AppAccents.Amber, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.isCurrentMonth) {
                            "بودجه این ماه"
                        } else {
                            "بودجه ${state.monthLabel}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                CardActionLabel(
                    text = if (summary.hasBudgets) "مدیریت" else "تعیین بودجه",
                    accent = AppAccents.Amber
                )
            }

            if (!summary.hasBudgets) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.selectedAccountId != null) {
                            "برای همین حساب سقف ماهانه تعیین کنید تا پیش از تمام شدن پول خبردار شوید."
                        } else {
                            "برای هر حساب سقف ماهانه تعیین کنید تا پیش از تمام شدن پول خبردار شوید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${privateDigits(summary.totalSpentRials, unit)} از " +
                        privateMoney(summary.totalBudgetRials, unit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(
                fraction = if (summary.totalBudgetRials <= 0L) {
                    0f
                } else {
                    (summary.totalSpentRials.toDouble() / summary.totalBudgetRials.toDouble()).toFloat()
                },
                overBudget = summary.isOverBudget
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
                }
            )

            Spacer(Modifier.height(10.dp))
            summary.rows.take(3).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.tag ?: "${row.bankName} • ${PersianDigits.toPersian(row.lastFour)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${PersianDigits.toPersian(row.usedPercent)}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.isOverBudget) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            if (summary.rows.size > 3) {
                Text(
                    text = "و ${PersianDigits.toPersian(summary.rows.size - 3)} حساب دیگر",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Small trailing "مدیریت ›" label used in dashboard feature cards. */
@Composable
private fun CardActionLabel(text: String, @Suppress("UNUSED_PARAMETER") accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Icon(
            imageVector = Icons.Outlined.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Icons.Outlined.Savings, accent = AppAccents.Emerald, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "قلک پس‌انداز",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                CardActionLabel(text = if (summary.hasGoals) "مدیریت" else "ساخت قلک", accent = AppAccents.Emerald)
            }

            if (!summary.hasGoals) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "هنوز قلکی نساخته‌اید. برای هدف‌هایتان مبلغ و مهلت بگذارید تا هر هفته " +
                        "بدانید چقدر باید کنار بگذارید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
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
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (summary.remainingRials <= 0L) {
                        "همهٔ هدف‌ها کامل شده‌اند"
                    } else {
                        "باقی‌مانده: ${privateMoney(summary.remainingRials, unit)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianDigits.toPersian(summary.progressPercent)}٪",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        icon = Icons.Outlined.CreditScore,
                        accent = if (summary.overdueCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            AppAccents.Rose
                        },
                        size = 38.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "بدهی‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                CardActionLabel(text = if (summary.hasDebts) "مدیریت" else "ثبت بدهی", accent = AppAccents.Rose)
            }

            if (!summary.hasDebts) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "هنوز بدهی‌ای ثبت نکرده‌اید. بدهی‌های بانکی، قرض‌ها یا بدهی‌های مستمر را " +
                        "ثبت کنید تا باقی‌مانده و سررسیدشان را ببینید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "باقی‌ماندهٔ بدهی‌ها",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${PersianDigits.toPersian(summary.activeCount)} بدهی فعال",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            BudgetProgressBar(fraction = summary.progressFraction, overBudget = false)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                    fontWeight = if (summary.overdueCount > 0) FontWeight.SemiBold else FontWeight.Normal
                )
                Text(
                    text = "${privateDigits(summary.paidRials, unit)} از " +
                        privateMoney(summary.totalRials, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon = Icons.Outlined.Insights, accent = AppAccents.Violet, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "تحلیل ${state.monthLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))

            if (state.bucketSplits.none { it.recordedRials > 0L }) {
                Text(
                    text = "هنوز مبلغی در سه سهم این ماه ثبت نشده است. با دکمهٔ «تحلیل ۵۰/۳۰/۲۰» " +
                        "در همین پایین، نیازها، خواسته‌ها و پس‌انداز را ثبت کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                BucketDonut(
                    splits = state.bucketSplits,
                    incomeRials = state.monthlyIncomeRials,
                    unit = unit
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "درآمد و هزینه ۶ ماه اخیر",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Insights,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("تحلیل ۵۰/۳۰/۲۰", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MonthlyBars(series: List<MonthSeries>) {
    val maxValue = maxOf(
        series.maxOfOrNull { maxOf(it.incomeRials, it.expenseRials) } ?: 0L,
        1L
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        series.forEach { month ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.height(92.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ChartBar(
                        fraction = month.incomeRials.toFloat() / maxValue.toFloat(),
                        color = incomeColor
                    )
                    ChartBar(
                        fraction = month.expenseRials.toFloat() / maxValue.toFloat(),
                        color = expenseColor
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = month.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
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
            .background(color)
    )
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AccountCarousel(accounts: List<Account>, onAccountClick: (Account) -> Unit, onAddAccount: () -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(end = 4.dp)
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
