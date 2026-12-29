package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.credit.OverdraftSimulationInput
import ir.hesabyar.app.domain.credit.OverdraftSimulationResult
import ir.hesabyar.app.domain.credit.OverdraftSimulator
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.accentTone
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.isPureBlackTheme
import ir.hesabyar.app.presentation.theme.modalSurfaceColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation
import ir.hesabyar.app.util.UiMoney

fun AccountType.icon(): ImageVector = when (this) {
    AccountType.CURRENT -> Icons.Outlined.AccountBalance
    AccountType.SHORT_TERM -> Icons.Outlined.Savings
    AccountType.QARZ_AL_HASANEH -> Icons.Outlined.VolunteerActivism
    AccountType.CASH -> Icons.Outlined.Payments
}

fun AccountType.accent(): Color = when (this) {
    AccountType.CURRENT -> AppAccents.Blue
    AccountType.SHORT_TERM -> AppAccents.Emerald
    AccountType.QARZ_AL_HASANEH -> AppAccents.Teal
    AccountType.CASH -> AppAccents.Emerald
}

/**
 * Three selectable account kinds: جاری (allows an agreed overdraft), کوتاه‌مدت and قرض‌الحسنه
 * (both must stay non-negative).
 */
@Composable
fun AccountTypeSelector(selected: AccountType, onSelect: (AccountType) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "نوع حساب",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "نوع حساب را از بانک بپرسید؛ فقط حساب «جاری» می‌تواند تا سقف اعتبار (اضافه برداشت) منفی شود.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AccountType.entries.forEach { type ->
            val isSelected = type == selected
            val accent = type.accent()
            val tone = accentTone(accent)
            Surface(
                onClick = { onSelect(type) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) tone.container else MaterialTheme.colorScheme.surface,
                tonalElevation = if (isSelected) 0.dp else 1.dp,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) {
                        tone.content.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTile(icon = type.icon(), accent = accent, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = type.labelFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) tone.content else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = type.descriptionFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(selected = isSelected, onClick = null)
                }
            }
        }
    }
}

/**
 * Overdraft ceiling field for a جاری account, with the income-based suggestion, the remaining
 * usable credit when the balance is negative, and a shortcut to the built-in simulator.
 */
@Composable
fun OverdraftFields(
    limitInput: String,
    onLimitChange: (String) -> Unit,
    suggestionRials: Long,
    suggestionFactorFa: String,
    onApplySuggestion: (() -> Unit)?,
    onOpenSimulator: (() -> Unit)?,
    modifier: Modifier = Modifier,
    currentBalanceRials: Long = 0L,
    unit: AmountUnit = LocalAmountUnit.current
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.CreditScore,
                    accent = AppAccents.Amber,
                    size = 36.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اضافه برداشت حساب جاری",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "سقفی که بانک برای این حساب تعیین کرده را وارد کنید؛ " +
                            "پیشنهاد برنامه قابل ویرایش است.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = limitInput,
                onValueChange = onLimitChange,
                label = { Text("سقف اضافه برداشت (${unit.labelFa})") },
                placeholder = { Text("مثلاً 50,000,000") },
                suffix = { Text(unit.labelFa) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = ThousandsSeparatorVisualTransformation(),
                colors = appTextFieldColors(),
                supportingText = {
                    Text(
                        if (suggestionRials > 0L) {
                            "پیشنهاد بر اساس درآمد شما: ${privateMoney(suggestionRials, unit)} — $suggestionFactorFa"
                        } else {
                            "برای پیشنهاد خودکار سقف، نوع درآمد و مبلغ آن را در تنظیمات وارد کنید. " +
                                "خالی گذاشتن یعنی بدون اضافه برداشت."
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (suggestionRials > 0L && onApplySuggestion != null) {
                TextButton(onClick = onApplySuggestion) {
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("اعمال پیشنهاد: ${privateMoney(suggestionRials, unit)}")
                }
            }

            val limitRials = if (limitInput.isBlank()) {
                0L
            } else {
                MoneyFormatter.parseToRials(limitInput, unit) ?: 0L
            }
            if (currentBalanceRials < 0L) {
                val available = OverdraftPolicy.availableCreditRials(
                    balanceRials = currentBalanceRials,
                    overdraftLimitRials = limitRials
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "قابل استفاده از سقف اضافه برداشت",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = privateMoney(available, unit),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (onOpenSimulator != null) {
                OutlinedButton(
                    onClick = onOpenSimulator,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("شبیه‌ساز اضافه برداشت")
                }
            }
        }
    }
}

/**
 * Interactive, read-only scenario simulator for a جاری account. Inputs are never persisted and
 * no ledger writes happen here; results use the same [OverdraftSimulator] as the unit tests.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverdraftSimulatorSheet(
    startingBalanceRials: Long,
    overdraftLimitRials: Long,
    defaultIncomeRials: Long,
    unit: AmountUnit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var incomeInput by rememberSaveable(unit) {
        mutableStateOf(UiMoney.inputValue(defaultIncomeRials, unit))
    }
    var spendingInput by rememberSaveable { mutableStateOf("") }
    var daysInput by rememberSaveable { mutableStateOf("30") }

    val parsedIncome = MoneyFormatter.parseToRials(incomeInput, unit) ?: 0L
    val parsedSpending = MoneyFormatter.parseToRials(spendingInput, unit)
    val days = PersianDigits.normalize(daysInput).filter { it.isDigit() }.toIntOrNull()
    val result: OverdraftSimulationResult? = if (
        parsedSpending != null && parsedSpending > 0L && days != null && days in 1..OverdraftSimulator.MAX_DAYS
    ) {
        OverdraftSimulator.simulate(
            OverdraftSimulationInput(
                startingBalanceRials = startingBalanceRials,
                overdraftLimitRials = overdraftLimitRials,
                incomeRials = parsedIncome,
                spendingBeforeIncomeRials = parsedSpending,
                daysUntilIncome = days
            )
        )
    } else {
        null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = modalSurfaceColor(),
        tonalElevation = if (isPureBlackTheme()) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(
                    icon = Icons.Outlined.Calculate,
                    accent = AppAccents.Amber,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "شبیه‌ساز اضافه برداشت",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "فقط یک شبیه‌سازی است؛ چیزی در حساب‌ها یا تراکنش‌ها ثبت نمی‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "بستن")
                }
            }

            Text(
                text = "موجودی فعلی: ${privateMoney(startingBalanceRials, unit)} • " +
                    "سقف اضافه برداشت: ${privateMoney(overdraftLimitRials, unit)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = spendingInput,
                onValueChange = { value ->
                    spendingInput = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
                },
                label = { Text("خرج پیش از واریز درآمد بعدی (${unit.labelFa})") },
                placeholder = { Text("مثلاً 25,000,000") },
                suffix = { Text(unit.labelFa) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = ThousandsSeparatorVisualTransformation(),
                colors = appTextFieldColors(),
                supportingText = {
                    Text("این مبلغ به‌طور مساوی روی روزهای مانده تا واریز درآمد پخش می‌شود.")
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = incomeInput,
                    onValueChange = { value ->
                        incomeInput = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
                    },
                    label = { Text("درآمد بعدی (${unit.labelFa})") },
                    placeholder = { Text("مثلاً 20,000,000") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    colors = appTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = daysInput,
                    onValueChange = { value ->
                        daysInput = PersianDigits.normalize(value).filter { it.isDigit() }.take(2)
                    },
                    label = { Text("روز تا واریز") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = appTextFieldColors(),
                    modifier = Modifier.width(120.dp)
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (result == null) {
                        Text(
                            text = "مبلغ خرج و «روز تا واریز» (۱ تا ${PersianDigits.toPersian(
                                OverdraftSimulator.MAX_DAYS
                            )} روز) را وارد کنید تا نتیجه نمایش داده شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "نتیجهٔ شبیه‌سازی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        SimulatorRow(
                            label = "کمترین موجودی",
                            value = privateMoney(result.lowestBalanceRials, unit),
                            valueColor = if (result.lowestBalanceRials < 0L) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        SimulatorRow(
                            label = "بیشترین اضافه برداشت",
                            value = privateMoney(result.maxOverdraftRials, unit),
                            valueColor = if (result.maxOverdraftRials > 0L) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        SimulatorRow(
                            label = "مدت در اضافه برداشت",
                            value = "${PersianDigits.toPersian(result.daysInOverdraft)} روز"
                        )
                        SimulatorRow(
                            label = "موجودی پس از واریز درآمد",
                            value = privateMoney(result.finalBalanceRials, unit),
                            valueColor = if (result.finalBalanceRials < 0L) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Text(
                            text = when {
                                result.exceedsLimit && overdraftLimitRials <= 0L ->
                                    "این حساب جاری سقف اضافه برداشت ندارد؛ پس این سناریو رد می‌شود."

                                result.exceedsLimit ->
                                    "این سناریو از سقف اضافه برداشت (${privateMoney(
                                        overdraftLimitRials,
                                        unit
                                    )}) بیشتر می‌شود و رد می‌شود."

                                result.incomeCoversDebt ->
                                    "در سقف اعتبار می‌ماند و درآمد بعدی بدهی اضافه برداشت را صاف می‌کند."

                                else ->
                                    "در سقف اعتبار می‌ماند، اما درآمد بعدی برای صاف‌کردن کل بدهی کافی نیست؛ " +
                                        "بدهی باقی‌مانده: ${privateMoney(-result.finalBalanceRials, unit)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (result.exceedsLimit || !result.incomeCoversDebt) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("بستن", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SimulatorRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
