package ir.hesabyar.app.presentation.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankLogoSmall
import ir.hesabyar.app.presentation.components.CategoryIcons
import ir.hesabyar.app.presentation.components.JalaliDatePickerDialog
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onAddAccountRequested: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.reset()
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AddTransactionEvent.Saved) onSaved()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "ثبت تراکنش جدید",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "بستن")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.type == TransactionType.EXPENSE,
                    onClick = { viewModel.onTypeChange(TransactionType.EXPENSE) },
                    label = { Text("هزینه") },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
                FilterChip(
                    selected = state.type == TransactionType.INCOME,
                    onClick = { viewModel.onTypeChange(TransactionType.INCOME) },
                    label = { Text("درآمد") },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.ArrowDownward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
                FilterChip(
                    selected = state.isTransfer,
                    onClick = { viewModel.onTypeChange(TransactionType.INTERNAL_TRANSFER) },
                    label = { Text("انتقال") },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }

            OutlinedTextField(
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

            if (state.accounts.isEmpty()) {
                Text(
                    text = "برای ثبت تراکنش ابتدا یک حساب اضافه کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onAddAccountRequested) {
                    Text("افزودن حساب")
                }
            } else {
                AccountSelector(
                    state = state,
                    label = if (state.isTransfer) "از حساب" else "حساب",
                    selectedId = state.selectedAccountId,
                    excludeAccountId = null,
                    onAccountSelected = viewModel::onAccountSelected,
                )
                if (state.isTransfer) {
                    AccountSelector(
                        state = state,
                        label = "به حساب",
                        selectedId = state.targetAccountId,
                        excludeAccountId = state.selectedAccountId,
                        onAccountSelected = viewModel::onTargetAccountSelected,
                    )
                    val amountRials = MoneyFormatter.parseToRials(
                        state.amountInput,
                        state.amountUnit,
                    )
                    if (amountRials != null && amountRials > state.sourceBalanceRials) {
                        Text(
                            text = "موجودی حساب مبدأ برای این انتقال کافی نیست؛ با این حال ثبت می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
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
                        text = "در حال آماده‌سازی دسته‌بندی‌ها…",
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

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("تاریخ: ${state.date.formatShort()}")
            }

            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text("توضیحات (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            state.error?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving && state.accounts.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (state.isTransfer) "ثبت انتقال" else "ثبت تراکنش",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSelector(
    state: AddTransactionUiState,
    label: String,
    selectedId: Long?,
    excludeAccountId: Long?,
    onAccountSelected: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = state.accounts.firstOrNull { it.id == selectedId }
    val value = selected?.let {
        "${it.bankName} • ${BidiText.isolate(CardFormatter.mask(it.cardNumber))}"
    } ?: "انتخاب حساب"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = selected?.let { account ->
                {
                    BankLogoSmall(
                        bankName = account.bankName,
                        colorHex = account.colorHex,
                    )
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            state.accounts
                .filter { it.isActive && it.id != excludeAccountId }
                .forEach { account ->
                    DropdownMenuItem(
                        leadingIcon = {
                            BankLogoSmall(
                                bankName = account.bankName,
                                colorHex = account.colorHex,
                            )
                        },
                        text = {
                            Column {
                                Text(account.bankName)
                                Text(
                                    text = BidiText.isolate(CardFormatter.mask(account.cardNumber)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        onClick = {
                            onAccountSelected(account.id)
                            expanded = false
                        },
                    )
                }
        }
    }
}
