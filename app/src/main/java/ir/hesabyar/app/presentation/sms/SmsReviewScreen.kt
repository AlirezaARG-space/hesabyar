package ir.hesabyar.app.presentation.sms

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.model.UnassignedSms
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.UiMoney
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsReviewScreen(
    onBack: () -> Unit,
    viewModel: SmsReviewViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val unit = LocalAmountUnit.current

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("بررسی پیامک‌ها", fontWeight = FontWeight.Bold) },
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
        if (!state.isLoading && state.inbox.isEmpty() && state.reconciliations.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.MarkEmailRead,
                title = "همه پیامک‌ها بررسی شده‌اند",
                subtitle = "پیامک مبهم یا مغایرت موجودی در انتظار بررسی وجود ندارد.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.inbox.isNotEmpty()) {
                    item { SectionHeader(title = "پیامک‌های بدون حساب") }
                    items(state.inbox, key = { "inbox-${it.id}" }) { sms ->
                        InboxCard(
                            sms = sms,
                            accounts = state.accounts,
                            unit = unit,
                            onAssign = viewModel::assign,
                        )
                    }
                }

                if (state.reconciliations.isNotEmpty()) {
                    item { SectionHeader(title = "مغایرت موجودی") }
                    items(state.reconciliations, key = { "rec-${it.id}" }) { item ->
                        ReconciliationCard(
                            item = item,
                            accounts = state.accounts,
                            unit = unit,
                            onApply = viewModel::applyReconciliation,
                            onDismiss = viewModel::dismissReconciliation,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxCard(
    sms: UnassignedSms,
    accounts: List<Account>,
    unit: ir.hesabyar.app.util.AmountUnit,
    onAssign: (Long, Long) -> Unit,
) {
    var selectedAccountId by rememberSaveable(sms.id) {
        mutableStateOf(accounts.firstOrNull()?.id)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (sms.type.isIncome) "واریز" else "برداشت",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (sms.type.isIncome) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
                Text(
                    text = privateMoney(sms.amountRials, unit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${sms.bankName ?: "بانک نامشخص"} · ${sms.sender}" +
                    (sms.lastFour?.let { " · ••$it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = JalaliDate.fromEpochMillis(sms.timestamp).formatNumeric(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = sms.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            Text(
                text = sms.bodyPreview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "ثبت در حساب:",
                style = MaterialTheme.typography.labelMedium,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accounts.forEach { account ->
                    FilterChip(
                        selected = selectedAccountId == account.id,
                        onClick = { selectedAccountId = account.id },
                        label = { Text("${account.bankName} ••${account.lastFourDigits}") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { selectedAccountId?.let { onAssign(sms.id, it) } },
                enabled = selectedAccountId != null,
            ) {
                Text("ثبت تراکنش")
            }
        }
    }
}

@Composable
private fun ReconciliationCard(
    item: Reconciliation,
    accounts: List<Account>,
    unit: ir.hesabyar.app.util.AmountUnit,
    onApply: (Long) -> Unit,
    onDismiss: (Long) -> Unit,
) {
    val account = accounts.firstOrNull { it.id == item.accountId }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = account?.let { "${it.bankName} ••${it.lastFourDigits}" } ?: "حساب",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "موجودی فعلی: ${privateMoney(item.currentBalanceRials, unit)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "موجودی گزارش بانک: ${privateMoney(item.parsedBalanceRials, unit)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "زمان: ${JalaliDate.fromEpochMillis(item.observedAt).formatNumeric()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onApply(item.id) }) {
                    Text("به‌روزرسانی موجودی")
                }
                OutlinedButton(onClick = { onDismiss(item.id) }) {
                    Text("نادیده گرفتن")
                }
            }
        }
    }
}
