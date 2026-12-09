package ir.hesabyar.app.presentation.accounts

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.sms.BankSmsSenders
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankBadge
import ir.hesabyar.app.presentation.components.BankCard
import ir.hesabyar.app.presentation.components.BankLogo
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
    val detectedBank = remember(state.cardNumber) { IranianBanks.detect(state.cardNumber) }

    LaunchedEffect(state.saved, state.deleted) {
        if (state.saved || state.deleted) onBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) "ویرایش حساب" else "افزودن حساب",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
                    }
                },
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
                    if (detectedBank != null) {
                        BankCard(
                            account = Account(
                                bankName = detectedBank.nameFa,
                                cardNumber = state.cardNumber,
                                balanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L,
                                colorHex = detectedBank.colorHex,
                                isActive = state.isActive,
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

                if (detectedBank != null) {
                    BankBadge(bankName = detectedBank.nameFa, colorHex = detectedBank.colorHex)
                }

                OutlinedTextField(
                    value = state.cardNumber,
                    onValueChange = viewModel::onCardNumberChange,
                    label = { Text("شماره کارت") },
                    placeholder = { Text("XXXX - XXXX - XXXX - XXXX") },
                    leadingIcon = {
                        if (detectedBank != null) {
                            BankLogo(
                                bankName = detectedBank.nameFa,
                                colorHex = detectedBank.colorHex,
                                size = 28.dp,
                            )
                        } else {
                            Icon(Icons.Outlined.CreditCard, contentDescription = null)
                        }
                    },
                    visualTransformation = CardNumberVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = state.cardNumber.length == 16 && detectedBank == null,
                    supportingText = {
                        Text(
                            detectedBank?.nameFa
                                ?: "با وارد کردن ۶ رقم اول، بانک به‌صورت خودکار تشخیص داده می‌شود.",
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.iban,
                    onValueChange = viewModel::onIbanChange,
                    label = { Text("شماره شبا (اختیاری)") },
                    placeholder = { Text("IR…") },
                    singleLine = true,
                    supportingText = { Text("۲۴ رقم بعد از IR — برای کپی و انتقال بین بانکی") },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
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
                                    "موجودی اولیه کارت را وارد کنید."
                                },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.smsSenderIdsInput,
                    onValueChange = viewModel::onSmsSenderIdsChange,
                    label = { Text("شناسه‌های فرستنده پیامک") },
                    placeholder = { Text("مثلاً 0983 000 9417") },
                    minLines = 1,
                    maxLines = 3,
                    supportingText = {
                        if (state.smsSenderIdsInput.isBlank()) {
                            Text(
                                text = "بدون شناسهٔ فرستنده، پیامک‌های بانکی این حساب ثبت نمی‌شوند.",
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            Text(
                                "فقط پیامک‌هایی که از این شناسه‌ها بیایند ثبت می‌شوند؛ چند شناسه را با کاما جدا کنید. " +
                                    "فاصله و خط تیره داخل شماره مشکلی ایجاد نمی‌کند.",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                val suggestedSenders = BankSmsSenders.suggestionsFor(
                    detectedBank?.nameFa ?: state.bankName,
                )
                if (suggestedSenders.isNotEmpty()) {
                    Text(
                        text = "پیشنهادی (از پیامک‌های خودتان تأیید کنید):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        suggestedSenders.forEach { sender ->
                            AssistChip(
                                onClick = { viewModel.addSmsSender(sender) },
                                label = { Text(sender) },
                            )
                        }
                    }
                }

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
