package ir.hesabyar.app.presentation.dashboard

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.MAX_ACCOUNTS
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.presentation.components.AddAccountCard
import ir.hesabyar.app.presentation.components.BankCard
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.components.TransactionRow
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.transactions.AddTransactionSheet
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.UiMoney

@Composable
fun DashboardScreen(
    onNavigateToAccounts: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (Long) -> Unit,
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
            item { DashboardHeader(monthLabel = state.monthLabel) }

            item {
                NetWorthCard(
                    totalBalanceRials = state.totalBalanceRials,
                    activeAccountCount = state.accounts.count { it.isActive },
                    monthlyIncomeRials = state.monthlyIncomeRials,
                    monthlyExpenseRials = state.monthlyExpenseRials,
                )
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
                    TransactionRow(transaction = transaction)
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
private fun DashboardHeader(monthLabel: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "حساب‌یار",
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
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Text(
                text = monthLabel,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun NetWorthCard(
    totalBalanceRials: Long,
    activeAccountCount: Int,
    monthlyIncomeRials: Long,
    monthlyExpenseRials: Long,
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
                Text(
                    text = "موجودی کل",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.75f),
                )
                Text(
                    text = "$activeAccountCount حساب فعال",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = UiMoney.display(totalBalanceRials, amountUnit),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(20.dp))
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
            text = "$sign ${UiMoney.display(amountRials, amountUnit)}",
            style = MaterialTheme.typography.titleSmall,
            color = iconTint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
