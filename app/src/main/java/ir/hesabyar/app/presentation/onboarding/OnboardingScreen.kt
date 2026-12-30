package ir.hesabyar.app.presentation.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.BankInfo
import ir.hesabyar.app.domain.model.DEFAULT_OVERDRAFT_RATE_BPS
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.presentation.accounts.CashColorPicker
import ir.hesabyar.app.presentation.components.AccountTypeSelector
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankBadge
import ir.hesabyar.app.presentation.components.BankCard
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.BankPickerDialog
import ir.hesabyar.app.presentation.components.BankPickerField
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.OverdraftFields
import ir.hesabyar.app.presentation.components.SmsSenderSelector
import ir.hesabyar.app.presentation.components.ThemeModeButton
import ir.hesabyar.app.presentation.components.toPersianSummary
import ir.hesabyar.app.presentation.security.AppLockSetupDialog
import ir.hesabyar.app.presentation.security.BiometricAuthenticator
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.accentTone
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.CardNumberVisualTransformation
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation
import ir.hesabyar.app.util.hasSmsPermissions

/**
 * First-launch flow: name, optional app lock, first account, then a "ready" confirmation.
 *
 * The account step is skipped when the install already has accounts (for example after
 * upgrading an existing phone), so onboarding never creates a duplicate account.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val biometricsAvailable = remember(context) { BiometricAuthenticator.isBiometricAvailable(context) }
    var showLockSetup by remember { mutableStateOf(false) }
    var hasSmsPermission by remember { mutableStateOf(context.hasSmsPermissions()) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasSmsPermission = context.hasSmsPermissions()
        // Save either way; a denied permission only skips the automatic import.
        viewModel.saveFirstAccount(syncSms = hasSmsPermission)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            if (state.step != OnboardingStep.READY) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ThemeModeButton(
                    mode = themeMode,
                    onClick = { viewModel.setThemeMode(themeMode.next()) }
                )
            }
            Spacer(Modifier.height(12.dp))

            when (state.step) {
                OnboardingStep.NAME -> NameStep(
                    name = state.name,
                    error = state.error,
                    onNameChange = viewModel::onNameChange,
                    onContinue = viewModel::continueFromName
                )

                OnboardingStep.INCOME -> IncomeStep(
                    state = state,
                    onIncomeTypeChange = viewModel::onIncomeTypeChange,
                    onIncomeInputChange = viewModel::onIncomeInputChange,
                    onContinue = viewModel::continueFromIncome,
                    onBack = viewModel::backToName
                )

                OnboardingStep.SECURITY -> SecurityStep(
                    lockAlreadyEnabled = state.lockEnabled,
                    biometricsAvailable = biometricsAvailable,
                    onEnableLock = { showLockSetup = true },
                    onSkip = { viewModel.finishSecurityStep(false) },
                    onBack = viewModel::backToIncome
                )

                OnboardingStep.ACCOUNT -> FirstAccountStep(
                    state = state,
                    hasSmsPermission = hasSmsPermission,
                    onCardNumberChange = viewModel::onCardNumberChange,
                    onBankSelected = viewModel::onBankSelected,
                    onCashNameChange = viewModel::onCashNameChange,
                    onColorSelected = viewModel::onColorSelected,
                    onAccountTypeChange = viewModel::onAccountTypeChange,
                    onOverdraftLimitChange = viewModel::onOverdraftLimitChange,
                    onApplySuggestion = viewModel::applySuggestedOverdraftLimit,
                    onSuffixChange = viewModel::onAccountSuffixChange,
                    onBalanceChange = viewModel::onBalanceChange,
                    onSmsSenderIdsChange = viewModel::onSmsSenderIdsChange,
                    onRefreshCandidates = viewModel::refreshSenderCandidates,
                    onSyncChange = viewModel::onSyncSmsChange,
                    onSave = {
                        if (!state.syncSms || state.accountType == AccountType.CASH) {
                            viewModel.saveFirstAccount(syncSms = false)
                        } else if (context.hasSmsPermissions()) {
                            viewModel.saveFirstAccount(syncSms = true)
                        } else {
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        }
                    },
                    onRetrySync = viewModel::retrySync,
                    onContinue = viewModel::continueAfterAccount,
                    onSkip = viewModel::skipAccount,
                    onBack = viewModel::backToSecurity
                )

                OnboardingStep.READY -> ReadyStep(
                    name = state.name,
                    hadExistingAccounts = state.hasExistingAccounts,
                    skippedAccount = state.skippedAccount,
                    onFinished = {
                        viewModel.finishOnboarding()
                        onFinished()
                    }
                )
            }
        }
    }

    if (showLockSetup) {
        AppLockSetupDialog(
            title = "قفل حساب‌یار",
            description = "برای قفل برنامه یک رمز تعیین کنید. رمز اجباری است و فقط به‌صورت هش " +
                "ذخیره می‌شود؛ اثر انگشت و الگو میانبرهای اختیاری‌اند.",
            submitLabel = "فعال‌سازی قفل",
            biometricAvailable = biometricsAvailable,
            onDismiss = { showLockSetup = false },
            onSubmit = { password, biometric, pattern ->
                if (viewModel.configureLock(password, biometric, pattern)) {
                    showLockSetup = false
                }
            }
        )
    }
}

@Composable
private fun StepHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp)
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun NameStep(name: String, error: String?, onNameChange: (String) -> Unit, onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(4.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(108.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "به حساب‌یار خوش آمدید",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "دفتر مالی شخصی شما؛ ساده، آفلاین و کاملاً روی همین گوشی.",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        WelcomeBullet("پیامک‌های بانکی خودکار به تراکنش تبدیل می‌شوند")
        WelcomeBullet("درآمد، هزینه و ماندهٔ هر کارت جدا محاسبه می‌شود")
        WelcomeBullet("هیچ داده‌ای از گوشی شما خارج نمی‌شود")
        Spacer(Modifier.height(28.dp))
        Text(
            text = "برای شروع، اسمی که دوست دارید در برنامه ببینید را بنویسید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            colors = appTextFieldColors(),
            value = name,
            onValueChange = onNameChange,
            label = { Text("نام شما") },
            placeholder = { Text("مثلاً علی") },
            trailingIcon = {
                ir.hesabyar.app.presentation.components.VoiceInputButton(
                    currentValue = name,
                    onTextResult = onNameChange
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onContinue,
            enabled = name.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("شروع کنیم", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WelcomeBullet(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun IncomeStep(
    state: OnboardingUiState,
    onIncomeTypeChange: (IncomeType) -> Unit,
    onIncomeInputChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    StepHeader(
        icon = Icons.Outlined.Payments,
        title = "درآمد شما",
        body = "کارمند با حقوق ثابت هستید یا آزادکار با درآمد متغیر؟ این پاسخ فقط برای پیشنهاد " +
            "سقف اضافه برداشت حساب جاری روی همین گوشی ذخیره می‌شود و هر وقت خواستید از " +
            "«تنظیمات» تغییرش می‌دهید."
    )
    Text(
        text = "نوع درآمد",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    IncomeType.entries.forEach { type ->
        val isSelected = state.incomeType == type
        val accent = if (type == IncomeType.FIXED_SALARY) AppAccents.Emerald else AppAccents.Amber
        val tone = accentTone(accent)
        Surface(
            onClick = { onIncomeTypeChange(type) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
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
                IconTile(
                    icon = if (type == IncomeType.FIXED_SALARY) {
                        Icons.Outlined.Work
                    } else {
                        Icons.Outlined.LaptopMac
                    },
                    accent = accent,
                    size = 38.dp
                )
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
    Spacer(Modifier.height(14.dp))
    val incomeRials = MoneyFormatter.parseToRials(state.incomeInput, state.amountUnit)
    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.incomeInput,
        onValueChange = onIncomeInputChange,
        label = {
            Text(
                when (state.incomeType) {
                    IncomeType.FIXED_SALARY -> "حقوق ثابت ماهانه (${state.amountUnit.labelFa})"
                    IncomeType.FLEXIBLE -> "میانگین درآمد ماهانه (${state.amountUnit.labelFa})"
                    null -> "درآمد ماهانه (${state.amountUnit.labelFa})"
                }
            )
        },
        suffix = { Text(state.amountUnit.labelFa) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = ThousandsSeparatorVisualTransformation(),
        supportingText = {
            when {
                incomeRials != null && incomeRials > 0L -> {
                    val suggestion = OverdraftPolicy.suggestedLimitRials(state.incomeType, incomeRials)
                    Text(
                        if (suggestion > 0L) {
                            "پیشنهاد سقف اضافه برداشت: ${privateMoney(suggestion, state.amountUnit)} " +
                                "(${OverdraftPolicy.suggestionFactorFa(state.incomeType)}) — قابل ویرایش در مرحلهٔ بعد"
                        } else {
                            "مبلغ درآمد فقط برای پیشنهاد سقف اضافه برداشت استفاده می‌شود."
                        }
                    )
                }

                else -> Text("این مبلغ فقط برای پیشنهاد سقف اضافه برداشت است و در گزارش‌ها نمایش داده نمی‌شود.")
            }
        },
        modifier = Modifier.fillMaxWidth()
    )

    state.error?.let { error ->
        Spacer(Modifier.height(10.dp))
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }

    Spacer(Modifier.height(18.dp))
    Button(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text("ادامه", fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("بازگشت") }
}

@Composable
private fun SecurityStep(
    lockAlreadyEnabled: Boolean,
    biometricsAvailable: Boolean,
    onEnableLock: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit
) {
    StepHeader(
        icon = Icons.Outlined.Shield,
        title = "محافظت از اطلاعات",
        body = "حساب‌یار با یک رمز مخصوص برنامه قفل می‌شود. رمز اجباری است و فقط به‌صورت هش " +
            "ذخیره می‌شود. اثر انگشت/چهره و الگو میانبرهای اختیاری برای ورود سریع‌ترند."
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (lockAlreadyEnabled) "قفل از قبل فعال است" else "قفل برنامه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (biometricsAvailable) {
                    "رمز برنامه روش اصلی است؛ اثر انگشت/چهره یا الگو را می‌توانید هم فعال کنید."
                } else {
                    "رمز برنامه همیشه کار می‌کند. این دستگاه حسگر اثر انگشت یا چهره ندارد؛ " +
                        "الگو اختیاری است."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    Button(
        onClick = onEnableLock,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (lockAlreadyEnabled) "ادامه با قفل فعال" else "فعال‌سازی قفل",
            fontWeight = FontWeight.SemiBold
        )
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onSkip,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text("ادامه بدون قفل")
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("بازگشت") }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FirstAccountStep(
    state: OnboardingUiState,
    hasSmsPermission: Boolean,
    onCardNumberChange: (String) -> Unit,
    onBankSelected: (BankInfo) -> Unit,
    onCashNameChange: (String) -> Unit,
    onColorSelected: (String) -> Unit,
    onAccountTypeChange: (AccountType) -> Unit,
    onOverdraftLimitChange: (String) -> Unit,
    onApplySuggestion: () -> Unit,
    onSuffixChange: (String) -> Unit,
    onBalanceChange: (String) -> Unit,
    onSmsSenderIdsChange: (String) -> Unit,
    onRefreshCandidates: () -> Unit,
    onSyncChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onRetrySync: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit
) {
    if (state.savedAccount) {
        AccountSavedStep(state = state, onRetrySync = onRetrySync, onContinue = onContinue)
        return
    }

    val isCash = state.accountType == AccountType.CASH
    val detectedFromCard = remember(state.cardNumber) { IranianBanks.detect(state.cardNumber) }
    val selectedBankName = state.bankName
    val hasValidCard = state.cardNumber.length == 16 && detectedFromCard != null
    var showBankPicker by remember { mutableStateOf(false) }

    StepHeader(
        icon = if (isCash) Icons.Outlined.Payments else Icons.Outlined.CreditCard,
        title = "اولین حساب یا صندوق",
        body = if (isCash) {
            "صندوق یا کیف پول نقدتان را بسازید. فقط نام و (اختیاری) موجودی فعلی را وارد کنید."
        } else {
            "حساب بانکی اصلی‌تان را اضافه کنید. با وارد کردن ۶ رقم اول کارت، بانک خودکار تشخیص داده " +
                "می‌شود؛ اگر حساب کارت بانکی ندارد، بانک را از فهرست انتخاب کنید. ثبت شناسهٔ فرستندهٔ " +
                "پیامک برای ثبت خودکار تراکنش‌ها الزامی است."
        }
    )

    if (!selectedBankName.isNullOrBlank()) {
        BankCard(
            account = Account(
                bankName = selectedBankName,
                cardNumber = if (isCash) "" else state.cardNumber,
                accountNumber = if (isCash) null else state.accountSuffix.ifBlank { null },
                balanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L,
                colorHex = state.colorHex,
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
                    imageVector = if (isCash) Icons.Outlined.Payments else Icons.Outlined.CreditCard,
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
    if (!selectedBankName.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        BankBadge(bankName = selectedBankName, colorHex = state.colorHex)
    }
    Spacer(Modifier.height(16.dp))

    AccountTypeSelector(
        selected = state.accountType,
        onSelect = onAccountTypeChange
    )
    Spacer(Modifier.height(14.dp))

    if (isCash) {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = state.bankName.orEmpty(),
            onValueChange = onCashNameChange,
            label = { Text("نام صندوق یا کیف نقد") },
            placeholder = { Text("مثلاً صندوق مغازه، کیف پول") },
            leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
            trailingIcon = {
                ir.hesabyar.app.presentation.components.VoiceInputButton(
                    currentValue = state.bankName.orEmpty(),
                    onTextResult = onCashNameChange
                )
            },
            singleLine = true,
            supportingText = { Text("بدون نیاز به شماره کارت، شبا یا پیامک بانکی.") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        CashColorPicker(
            selectedHex = state.colorHex,
            onSelect = onColorSelected
        )
        Spacer(Modifier.height(12.dp))
    } else {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = state.cardNumber,
            onValueChange = onCardNumberChange,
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
                            "اگر حساب کارت بانکی ندارد، خالی بگذارید و بانک را انتخاب کنید."

                        detectedFromCard != null -> detectedFromCard.nameFa

                        state.cardNumber.length == 16 ->
                            "شماره کارت ۱۶ رقمی یکی از بانک‌های پشتیبانی‌شده را وارد کنید."

                        else -> "با وارد کردن ۶ رقم اول، بانک خودکار تشخیص داده می‌شود."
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
            onClick = { showBankPicker = true },
            modifier = Modifier.padding(top = 10.dp)
        )

        if (state.accountType == AccountType.CURRENT) {
            Spacer(Modifier.height(12.dp))
            OverdraftFields(
                limitInput = state.overdraftLimitInput,
                onLimitChange = onOverdraftLimitChange,
                suggestionRials = state.suggestedOverdraftLimitRials,
                suggestionFactorFa = state.suggestionFactorFa,
                onApplySuggestion = onApplySuggestion,
                onOpenSimulator = null,
                currentBalanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L,
                unit = state.amountUnit
            )
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            colors = appTextFieldColors(),
            value = state.accountSuffix,
            onValueChange = onSuffixChange,
            label = { Text("۵ رقم آخر شماره حساب") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = state.accountSuffix.isNotEmpty() && state.accountSuffix.length != 5,
            supportingText = {
                Text(
                    if (state.accountSuffix.isNotEmpty() && state.accountSuffix.length != 5) {
                        "شماره حساب باید ۵ رقم باشد."
                    } else {
                        "همان ۵ رقمی که در پیامک بانک بعد از «شماره حساب» می‌آید."
                    }
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
    }

    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.balanceInput,
        onValueChange = onBalanceChange,
        label = { Text("موجودی فعلی (${state.amountUnit.labelFa}) — اختیاری") },
        suffix = { Text(state.amountUnit.labelFa) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = ThousandsSeparatorVisualTransformation(),
        supportingText = {
            val rials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit)
            if (rials != null && rials > 0L) {
                AmountWordsPreview(amountRials = rials, unit = state.amountUnit)
            } else {
                Text("می‌توانید خالی بگذارید و بعداً از تراکنش‌ها تنظیم کنید.")
            }
        },
        modifier = Modifier.fillMaxWidth()
    )

    if (!isCash) {
        Spacer(Modifier.height(10.dp))

        SmsSenderSelector(
            selectedInput = state.smsSenderIdsInput,
            onInputChange = onSmsSenderIdsChange,
            candidates = state.senderCandidates,
            candidatesLoaded = state.candidatesLoaded,
            isLoadingCandidates = state.isLoadingCandidates,
            onLoadCandidates = onRefreshCandidates
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "همگام‌سازی پیامک‌های قبلی",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (hasSmsPermission) {
                        "پیامک‌های بانکی موجود در گوشی یک‌بار بررسی و ثبت می‌شوند."
                    } else {
                        "برای این کار یک‌بار اجازهٔ خواندن پیامک لازم است. رد کردن آن ثبت دستی را محدود نمی‌کند."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = state.syncSms,
                onCheckedChange = onSyncChange
            )
        }
    }

    state.error?.let {
        Spacer(Modifier.height(8.dp))
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }

    Spacer(Modifier.height(16.dp))
    Button(
        onClick = onSave,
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
                text = when {
                    isCash -> "ثبت صندوق و ادامه"
                    state.syncSms -> "ثبت حساب و همگام‌سازی"
                    else -> "ثبت حساب و ادامه"
                },
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onSkip,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text("فعلاً رد کن")
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("بازگشت") }

    if (showBankPicker) {
        BankPickerDialog(
            selectedBankName = selectedBankName,
            onDismiss = { showBankPicker = false },
            onSelect = { bank ->
                onBankSelected(bank)
                showBankPicker = false
            }
        )
    }
}

@Composable
private fun AccountSavedStep(state: OnboardingUiState, onRetrySync: () -> Unit, onContinue: () -> Unit) {
    StepHeader(
        icon = Icons.Outlined.CheckCircle,
        title = "حساب ثبت شد",
        body = "حساب اول با موفقیت اضافه شد."
    )
    Spacer(Modifier.height(4.dp))

    when {
        state.isSyncing -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "در حال بررسی پیامک‌های بانکی…",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "بسته به تعداد پیامک‌های گوشی ممکن است چند لحظه طول بکشد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        state.syncError != null -> {
            Text(
                text = state.syncError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRetrySync,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تلاش دوباره")
            }
        }

        state.syncSummary != null -> {
            Text(
                text = state.syncSummary.toPersianSummary(),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "بعداً هم می‌توانید از «تنظیمات» همگام‌سازی کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(24.dp))
    Button(
        onClick = onContinue,
        enabled = !state.isSyncing,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text("ادامه", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReadyStep(name: String, hadExistingAccounts: Boolean, skippedAccount: Boolean, onFinished: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(82.dp)
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "همه چیز آماده است",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (name.isBlank()) {
                "حساب‌یار آماده استفاده است."
            } else {
                "«${name.trim()}» عزیز، حساب‌یار آماده است."
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                hadExistingAccounts ->
                    "حساب‌های قبلی شما حفظ شده‌اند. از داشبورد می‌توانید تراکنش‌ها را ببینید."

                skippedAccount ->
                    "بعداً می‌توانید از بخش «حساب‌ها» اولین کارت بانکی‌تان را اضافه کنید."

                else ->
                    "حساب اول ثبت شد. از این به بعد می‌توانید تراکنش، انتقال و تحلیل‌ها را ببینید."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onFinished,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("ورود به حساب‌یار", fontWeight = FontWeight.SemiBold)
        }
    }
}
