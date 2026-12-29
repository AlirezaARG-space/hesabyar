package ir.hesabyar.app.presentation.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.accent
import ir.hesabyar.app.presentation.components.maskedCardOrAccount
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.privateDigits
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    onAddAccount: () -> Unit,
    onEditAccount: (Long) -> Unit,
    viewModel: AccountsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val activeAccounts = state.accounts.filter { it.isActive }
    val totalBalance = activeAccounts.sumOf { it.balanceRials }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "حساب‌های من",
                icon = Icons.Outlined.CreditCard,
                iconAccent = AppAccents.Blue
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (state.canAddAccount) {
                        onAddAccount()
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "حداکثر ${PersianDigits.toPersian(state.limit)} حساب پشتیبانی می‌شود."
                            )
                        }
                    }
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("افزودن حساب", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AccountsSummaryCard(
                    totalBalanceRials = totalBalance,
                    activeCount = activeAccounts.size,
                    totalCount = state.accounts.size,
                    limit = state.limit,
                    unit = state.amountUnit
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حساب‌های بانکی شما",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "${PersianDigits.toPersian(
                                state.accounts.size
                            )} از ${PersianDigits.toPersian(state.limit)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (state.accounts.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.CreditCard,
                        title = "هنوز حسابی اضافه نکرده‌اید",
                        subtitle = "شماره کارت را وارد کنید؛ نام بانک و رنگ کارت خودکار تشخیص داده می‌شود.",
                        actionText = "افزودن حساب",
                        onAction = onAddAccount
                    )
                }
            } else {
                items(state.accounts, key = { it.id }) { account ->
                    AccountListRow(
                        account = account,
                        onClick = { onEditAccount(account.id) }
                    )
                }
            }

            if (!state.canAddAccount) {
                item {
                    Text(
                        text = "به سقف ${PersianDigits.toPersian(
                            state.limit
                        )} حساب رسیده‌اید. برای افزودن حساب جدید، ابتدا یکی از حساب‌ها را حذف کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountsSummaryCard(
    totalBalanceRials: Long,
    activeCount: Int,
    totalCount: Int,
    limit: Int,
    unit: ir.hesabyar.app.util.AmountUnit
) {
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF2874E8), Color(0xFF1E4FB8), Color(0xFF152E7A)),
            start = Offset.Zero,
            end = Offset(1000f, 600f)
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
                color = Color.White.copy(alpha = 0.08f),
                radius = size.height * 1.1f,
                center = Offset(size.width * 0.95f, size.height * 0.05f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.06f, size.height * 1.05f)
            )
        }
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        size = 36.dp,
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "موجودی کل حساب‌های فعال",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${PersianDigits.toPersian(totalCount)} از ${PersianDigits.toPersian(limit)} حساب",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = privateMoney(totalBalanceRials, unit),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${PersianDigits.toPersian(activeCount)} حساب فعال داری",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun AccountListRow(account: Account, onClick: () -> Unit) {
    val amountUnit = LocalAmountUnit.current

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BankLogo(
                bankName = account.bankName,
                colorHex = account.colorHex,
                size = 50.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = account.bankName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!account.isActive) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "غیرفعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = BidiText.isolate(account.maskedCardOrAccount()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (account.cardNumber.isNotBlank()) {
                    account.accountNumber?.takeIf { it.isNotBlank() }?.let { number ->
                        Text(
                            text = "شماره حساب: ${PersianDigits.toPersian(number.takeLast(5))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = account.accountType.accent().copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = account.accountType.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = account.accountType.accent(),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                        )
                    }
                }
                if (account.accountType == AccountType.CURRENT &&
                    account.overdraftLimitRials > 0L
                ) {
                    if (account.balanceRials < 0L) {
                        Text(
                            text = "بدهی اضافه برداشت: ${privateDigits(-account.balanceRials, amountUnit)} ${
                                amountUnit.labelFa
                            } از سقف ${privateDigits(account.overdraftLimitRials, amountUnit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "قابل استفاده: ${
                                privateDigits(
                                    OverdraftPolicy.availableCreditRials(account),
                                    amountUnit
                                )
                            } ${amountUnit.labelFa}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "سقف اضافه برداشت: ${privateDigits(account.overdraftLimitRials, amountUnit)} ${
                                amountUnit.labelFa
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = privateDigits(account.balanceRials, amountUnit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (account.balanceRials < 0L) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = if (account.balanceRials < 0L) "بدهی (${amountUnit.labelFa})" else amountUnit.labelFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (account.balanceRials < 0L) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = "ویرایش",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
