package ir.hesabyar.app.presentation.accounts

import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.components.AppTopBar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.DEFAULT_OVERDRAFT_RATE_BPS
import ir.hesabyar.app.presentation.components.AccountTypeSelector
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankBadge
import ir.hesabyar.app.presentation.components.BankCard
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.BankPickerDialog
import ir.hesabyar.app.presentation.components.BankPickerField
import ir.hesabyar.app.presentation.components.OverdraftFields
import ir.hesabyar.app.presentation.components.OverdraftSimulatorSheet
import ir.hesabyar.app.presentation.components.SmsSenderSelector
import ir.hesabyar.app.util.CardNumberVisualTransformation
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation

/** Account SMS carry only the last five digits of the account number. */
private const val ACCOUNT_SUFFIX_DIGITS = 5

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountFormScreen(
    onBack: () -> Unit,
    viewModel: AccountFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var showBankPicker by rememberSaveable { mutableStateOf(false) }
    var showSimulator by rememberSaveable { mutableStateOf(false) }
    val detectedFromCard = remember(state.cardNumber) { IranianBanks.detect(state.cardNumber) }
    val selectedBankName = state.bankName
    val hasValidCard = state.cardNumber.length == 16 && detectedFromCard != null

    LaunchedEffect(state.saved, state.deleted) {
        if (state.saved || state.deleted) onBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (state.isEditing) "ویرایش حساب" else "افزودن حساب",
                icon = if (state.isEditing) Icons.Outlined.Edit else Icons.Outlined.CreditCard,
                iconAccent = AppAccents.Blue,
                onBack = onBack,
            )
        },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedBankName != null) {
                        BankCard(
                            account = Account(
                                bankName = selectedBankName,
                                cardNumber = state.cardNumber,
                                accountNumber = state.accountNumber.ifBlank { null },
                                balanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L,
                                colorHex = state.colorHex,
                                isActive = state.isActive,
                                accountType = state.accountType,
                                overdraftLimitRials = if (state.accountType == AccountType.CURRENT) {
                                    state.parsedOverdraftLimitRials
                                } else {
                                    0L
                                },
                                overdraftRateBps = state.parsedOverdraftRateBps,
                            ),
                            onClick = {},
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(178.dp),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CreditCard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "پیش‌نمایش کارت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                if (selectedBankName != null) {
                    BankBadge(bankName = selectedBankName, colorHex = state.colorHex)
                }

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = state.cardNumber,
                    onValueChange = viewModel::onCardNumberChange,
                    label = { Text("شماره کارت") },
                    placeholder = { Text("XXXX - XXXX - XXXX - XXXX") },
                    leadingIcon = {
                        if (selectedBankName != null) {
                            BankLogo(
                                bankName = selectedBankName,
                                colorHex = state.colorHex,
                                size = 28.dp,
                            )
                        } else {
                            Icon(Icons.Outlined.CreditCard, contentDescription = null)
                        }
                    },
                    visualTransformation = CardNumberVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = state.cardNumber.length == 16 && detectedFromCard == null,
                    supportingText = {
                        Text(
                            when {
                                state.cardNumber.isEmpty() ->
                                    "اگر این حساب کارت بانکی ندارد، خالی بگذارید و بانک را انتخاب کنید."
                                detectedFromCard != null -> detectedFromCard.nameFa
                                state.cardNumber.length == 16 ->
                                    "بانک این شماره کارت شناسایی نشد. شماره کارت دیگری وارد کنید یا بانک را انتخاب کنید."
                                else ->
                                    "با وارد کردن ۶ رقم اول، بانک به‌صورت خودکار تشخیص داده می‌شود."
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                BankPickerField(
                    bankName = selectedBankName,
                    colorHex = state.colorHex,
                    enabled = !hasValidCard,
                    supportingText = if (hasValidCard) {
                        "بانک از روی شماره کارت تشخیص داده شد."
                    } else {
                        "برای حساب‌هایی که کارت بانکی ندارند، بانک را از این فهرست انتخاب کنید."
                    },
                    onClick = { showBankPicker = true },
                )

                AccountTypeSelector(
                    selected = state.accountType,
                    onSelect = viewModel::onAccountTypeChange,
                )

                if (state.accountType == AccountType.CURRENT) {
                    OverdraftFields(
                        limitInput = state.overdraftLimitInput,
                        onLimitChange = viewModel::onOverdraftLimitChange,
                        rateInput = state.overdraftRateInput,
                        onRateChange = viewModel::onOverdraftRateChange,
                        suggestionRials = state.suggestedOverdraftLimitRials,
                        suggestionFactorFa = state.suggestionFactorFa,
                        onApplySuggestion = viewModel::applySuggestedOverdraftLimit,
                        onOpenSimulator = { showSimulator = true },
                        unit = state.amountUnit,
                    )
                }

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = state.iban,
                    onValueChange = viewModel::onIbanChange,
                    label = { Text("شماره شبا (اختیاری)") },
                    placeholder = { Text("IR…") },
                    singleLine = true,
                    supportingText = { Text("۲۴ رقم بعد از IR — برای کپی و انتقال بین بانکی") },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = state.accountNumber,
                    onValueChange = viewModel::onAccountNumberChange,
                    label = { Text("۵ رقم آخر شماره حساب") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = state.accountNumber.isNotEmpty() &&
                        state.accountNumber.length != ACCOUNT_SUFFIX_DIGITS,
                    supportingText = {
                        if (state.accountNumber.isNotEmpty() &&
                            state.accountNumber.length != ACCOUNT_SUFFIX_DIGITS
                        ) {
                            Text(
                                text = "شماره حساب باید ۵ رقم باشد.",
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            Text(
                                "همان ۵ رقمی که در پیامک بانک بعد از «شماره حساب» می‌آید؛ " +
                                    "برای تطبیق تراکنش‌ها با همین حساب لازم است.",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = state.balanceInput,
                    onValueChange = viewModel::onBalanceChange,
                    label = { Text("موجودی (${state.amountUnit.labelFa})") },
                    suffix = { Text(state.amountUnit.labelFa) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    supportingText = {
                        val rials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit)
                        if (rials != null && rials > 0L) {
                            AmountWordsPreview(amountRials = rials, unit = state.amountUnit)
                        } else {
                            Text(
                                if (state.isEditing) {
                                    "برای هم‌خوان ماندن با تراکنش‌ها، موجودی را از طریق ثبت تراکنش تغییر دهید."
                                } else {
                                    "موجودی اولیه حساب را وارد کنید."
                                },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                SmsSenderSelector(
                    selectedInput = state.smsSenderIdsInput,
                    onInputChange = viewModel::onSmsSenderIdsChange,
                    candidates = state.senderCandidates,
                    candidatesLoaded = state.candidatesLoaded,
                    isLoadingCandidates = state.isLoadingCandidates,
                    onLoadCandidates = viewModel::refreshSenderCandidates,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حساب فعال",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "حساب‌های غیرفعال در موجودی کل محاسبه نمی‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.isActive,
                        onCheckedChange = viewModel::onActiveChange,
                    )
                }

                state.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = viewModel::save,
                    enabled = !state.isSaving,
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
                            text = if (state.isEditing) "ذخیره تغییرات" else "ثبت حساب",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (state.isEditing) {
                    OutlinedButton(
                        onClick = { showDeleteConfirmation = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("حذف حساب", color = MaterialTheme.colorScheme.error)
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showBankPicker) {
        BankPickerDialog(
            selectedBankName = selectedBankName,
            onDismiss = { showBankPicker = false },
            onSelect = { bank ->
                viewModel.onBankSelected(bank)
                showBankPicker = false
            },
        )
    }

    if (showSimulator) {
        val startingBalance = if (state.balanceInput.isBlank()) {
            0L
        } else {
            MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L
        }
        OverdraftSimulatorSheet(
            startingBalanceRials = startingBalance,
            overdraftLimitRials = state.parsedOverdraftLimitRials,
            annualRateBps = state.parsedOverdraftRateBps,
            defaultIncomeRials = state.profileMonthlyIncomeRials,
            unit = state.amountUnit,
            onDismiss = { showSimulator = false },
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("حذف حساب") },
            text = {
                Text(
                    "با حذف این حساب، همه تراکنش‌های مرتبط با آن نیز حذف می‌شوند. این کار قابل بازگشت نیست.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        viewModel.delete()
                    },
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("انصراف")
                }
            },
        )
    }
}
