package ir.hesabyar.app.presentation.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.BankBadge
import ir.hesabyar.app.presentation.components.BankCard
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.BankPickerDialog
import ir.hesabyar.app.presentation.components.BankPickerField
import ir.hesabyar.app.presentation.components.OverdraftFields
import ir.hesabyar.app.presentation.components.OverdraftSimulatorSheet
import ir.hesabyar.app.presentation.components.SmsSenderSelector
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.util.CardNumberVisualTransformation
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation

/** Account SMS carry only the last five digits of the account number. */
private const val ACCOUNT_SUFFIX_DIGITS = 5

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountFormScreen(onBack: () -> Unit, viewModel: AccountFormViewModel = hiltViewModel()) {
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
                onBack = onBack
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isCash = state.accountType == AccountType.CASH
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedBankName != null && selectedBankName.isNotBlank()) {
                        BankCard(
                            account = Account(
                                bankName = selectedBankName,
                                cardNumber = if (isCash) "" else state.cardNumber,
                                accountNumber = if (isCash) null else state.accountNumber.ifBlank { null },
                                balanceRials = state.currentBalanceRials,
                                colorHex = state.colorHex,
                                isActive = state.isActive,
                                accountType = state.accountType,
                                overdraftLimitRials = if (state.accountType == AccountType.CURRENT) {
                                    state.parsedOverdraftLimitRials
                                } else {
                                    0L
                                }
                            ),
                            onClick = {}
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(178.dp),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isCash) {
                                        Icons.Outlined.Payments
                                    } else {
                                        Icons.Outlined.CreditCard
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (isCash) "پیش‌نمایش صندوق نقد" else "پیش‌نمایش کارت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedBankName != null && selectedBankName.isNotBlank()) {
                    BankBadge(bankName = selectedBankName, colorHex = state.colorHex)
                }

                AccountTypeSelector(
                    selected = state.accountType,
                    onSelect = viewModel::onAccountTypeChange
                )

                if (isCash) {
                    OutlinedTextField(
                        colors = appTextFieldColors(),
                        value = state.bankName.orEmpty(),
                        onValueChange = viewModel::onCashNameChange,
                        label = { Text("نام صندوق یا کیف نقد") },
                        placeholder = { Text("مثلاً صندوق مغازه، کیف پول") },
                        leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
                        trailingIcon = {
                            ir.hesabyar.app.presentation.components.VoiceInputButton(
                                currentValue = state.bankName.orEmpty(),
                                onTextResult = viewModel::onCashNameChange
                            )
                        },
                        singleLine = true,
                        supportingText = { Text("بدون نیاز به شماره کارت، شبا یا پیامک بانکی.") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CashColorPicker(
                        selectedHex = state.colorHex,
                        onSelect = viewModel::onColorSelected
                    )
                } else {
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
                                    size = 28.dp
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
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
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
                        onClick = { showBankPicker = true }
                    )

                    if (state.accountType == AccountType.CURRENT) {
                        OverdraftFields(
                            limitInput = state.overdraftLimitInput,
                            onLimitChange = viewModel::onOverdraftLimitChange,
                            suggestionRials = state.suggestedOverdraftLimitRials,
                            suggestionFactorFa = state.suggestionFactorFa,
                            onApplySuggestion = viewModel::applySuggestedOverdraftLimit,
                            onOpenSimulator = { showSimulator = true },
                            currentBalanceRials = state.currentBalanceRials,
                            unit = state.amountUnit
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
                        modifier = Modifier.fillMaxWidth()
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
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Text(
                                    "همان ۵ رقمی که در پیامک بانک بعد از «شماره حساب» می‌آید؛ " +
                                        "برای تطبیق تراکنش‌ها با همین حساب لازم است."
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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
                                } else if (isCash) {
                                    "موجودی فعلی پول نقد در این صندوق را وارد کنید."
                                } else {
                                    "موجودی اولیه حساب را وارد کنید."
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isCash) {
                    SmsSenderSelector(
                        selectedInput = state.smsSenderIdsInput,
                        onInputChange = viewModel::onSmsSenderIdsChange,
                        candidates = state.senderCandidates,
                        candidatesLoaded = state.candidatesLoaded,
                        isLoadingCandidates = state.isLoadingCandidates,
                        onLoadCandidates = viewModel::refreshSenderCandidates
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حساب فعال",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "حساب‌های غیرفعال در موجودی کل محاسبه نمی‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.isActive,
                        onCheckedChange = viewModel::onActiveChange
                    )
                }

                state.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = viewModel::save,
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = if (state.isEditing) "ذخیره تغییرات" else "ثبت حساب",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (state.isEditing) {
                    OutlinedButton(
                        onClick = { showDeleteConfirmation = true },
                        modifier = Modifier.fillMaxWidth()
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
            }
        )
    }

    if (showSimulator) {
        OverdraftSimulatorSheet(
            startingBalanceRials = state.currentBalanceRials,
            overdraftLimitRials = state.parsedOverdraftLimitRials,
            defaultIncomeRials = state.profileMonthlyIncomeRials,
            unit = state.amountUnit,
            onDismiss = { showSimulator = false }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("حذف حساب") },
            text = {
                Text(
                    "با حذف این حساب، همه تراکنش‌های مرتبط با آن نیز حذف می‌شوند. این کار قابل بازگشت نیست."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        viewModel.delete()
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

private val CASH_COLOR_SWATCHES = listOf(
    "#0F766E", // Teal
    "#00897B", // Sea Green
    "#059669", // Emerald
    "#15803D", // Forest
    "#0284C7", // Sky
    "#2563EB", // Royal Blue
    "#1D4ED8", // Cobalt
    "#4F46E5", // Indigo
    "#7C3AED", // Violet
    "#9333EA", // Purple
    "#C026D3", // Fuchsia
    "#BE123C", // Rose
    "#DC2626", // Crimson
    "#EA580C", // Orange
    "#D97706", // Amber
    "#334155" // Slate
)

@Composable
internal fun CashColorPicker(selectedHex: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "رنگ کارت حساب / صندوق",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        val colorRowState = androidx.compose.foundation.lazy.rememberLazyListState()
        ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = colorRowState) {
            androidx.compose.foundation.lazy.LazyRow(
                state = colorRowState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(CASH_COLOR_SWATCHES.size) { index ->
                    val hex = CASH_COLOR_SWATCHES[index]
                    val color = remember(hex) {
                        Color(android.graphics.Color.parseColor(hex))
                    }
                    val isSelected = selectedHex.equals(hex, ignoreCase = true)
                    Surface(
                        shape = CircleShape,
                        border = if (isSelected) {
                            BorderStroke(2.5.dp, MaterialTheme.colorScheme.onBackground)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onSelect(hex) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isSelected) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
