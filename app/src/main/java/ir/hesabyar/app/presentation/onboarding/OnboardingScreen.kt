package ir.hesabyar.app.presentation.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import ir.hesabyar.app.presentation.components.toPersianSummary
import ir.hesabyar.app.presentation.security.BiometricAuthenticator
import ir.hesabyar.app.presentation.security.findFragmentActivity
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
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val biometricsAvailable = remember(context) { BiometricAuthenticator.isAvailable(context) }
    var securityError by remember { mutableStateOf<String?>(null) }
    var hasSmsPermission by remember { mutableStateOf(context.hasSmsPermissions()) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasSmsPermission = context.hasSmsPermissions()
        // Save either way; a denied permission only skips the automatic import.
        viewModel.saveFirstAccount(syncSms = hasSmsPermission)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            if (state.step != OnboardingStep.READY) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }

            when (state.step) {
                OnboardingStep.NAME -> NameStep(
                    name = state.name,
                    error = state.error,
                    onNameChange = viewModel::onNameChange,
                    onContinue = viewModel::continueFromName,
                )

                OnboardingStep.SECURITY -> SecurityStep(
                    lockAlreadyEnabled = state.lockEnabled,
                    biometricsAvailable = biometricsAvailable,
                    error = securityError,
                    onEnableLock = {
                        securityError = null
                        if (activity == null || !biometricsAvailable) {
                            securityError = "روی این دستگاه اثر انگشت یا رمز ورود تنظیم نشده است."
                        } else {
                            BiometricAuthenticator.prompt(
                                activity = activity,
                                title = "قفل حساب‌یار",
                                subtitle = "برای فعال‌سازی قفل، هویت خود را تأیید کنید.",
                                onSuccess = { viewModel.finishSecurityStep(true) },
                                onCancel = {},
                                onError = { securityError = it },
                            )
                        }
                    },
                    onSkip = { viewModel.finishSecurityStep(false) },
                    onBack = viewModel::backToName,
                )

                OnboardingStep.ACCOUNT -> FirstAccountStep(
                    state = state,
                    hasSmsPermission = hasSmsPermission,
                    onCardNumberChange = viewModel::onCardNumberChange,
                    onSuffixChange = viewModel::onAccountSuffixChange,
                    onBalanceChange = viewModel::onBalanceChange,
                    onSmsSenderIdsChange = viewModel::onSmsSenderIdsChange,
                    onAddSender = viewModel::addSmsSender,
                    onSyncChange = viewModel::onSyncSmsChange,
                    onSave = {
                        if (!state.syncSms) {
                            viewModel.saveFirstAccount(syncSms = false)
                        } else if (context.hasSmsPermissions()) {
                            viewModel.saveFirstAccount(syncSms = true)
                        } else {
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS,
                                ),
                            )
                        }
                    },
                    onRetrySync = viewModel::retrySync,
                    onContinue = viewModel::continueAfterAccount,
                    onSkip = viewModel::skipAccount,
                    onBack = viewModel::backToSecurity,
                )

                OnboardingStep.READY -> ReadyStep(
                    name = state.name,
                    hadExistingAccounts = state.hasExistingAccounts,
                    skippedAccount = state.skippedAccount,
                    onFinished = {
                        viewModel.finishOnboarding()
                        onFinished()
                    },
                )
            }
        }
    }
}

@Composable
private fun StepHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun NameStep(
    name: String,
    error: String?,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    StepHeader(
        icon = Icons.Outlined.Person,
        title = "به حساب‌یار خوش آمدید",
        body = "حساب‌یار دفتر مالی شخصی شماست؛ همهٔ داده‌ها روی همین دستگاه می‌مانند. " +
            "برای شروع، اسمی که دوست دارید در برنامه ببینید را بنویسید.",
    )

    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("نام شما") },
        placeholder = { Text("مثلاً علی") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )
    Spacer(Modifier.height(8.dp))
    error?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(8.dp))
    }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = onContinue,
        enabled = name.isNotBlank(),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text("ادامه", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SecurityStep(
    lockAlreadyEnabled: Boolean,
    biometricsAvailable: Boolean,
    error: String?,
    onEnableLock: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    StepHeader(
        icon = Icons.Outlined.Shield,
        title = "محافظت از اطلاعات",
        body = "می‌توانید حساب‌یار را با اثر انگشت، چهره، الگو، رمز یا گذرواژهٔ دستگاه قفل کنید. " +
            "در این حالت هنگام ورود و بازگشت از پس‌زمینه، تأیید هویت لازم است.",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (lockAlreadyEnabled) "قفل از قبل فعال است" else "قفل برنامه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (biometricsAvailable) {
                    "روش‌های موجود: اثر انگشت، چهره یا رمز/الگو/گذرواژهٔ دستگاه. " +
                        "هیچ رمزی داخل برنامه ذخیره نمی‌شود."
                } else {
                    "روی این دستگاه هیچ اثر انگشت یا رمز ورودی تنظیم نشده است. " +
                        "می‌توانید بعداً از تنظیمات دستگاه و برنامه قفل را فعال کنید."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    error?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(8.dp))
    }

    Button(
        onClick = onEnableLock,
        enabled = biometricsAvailable,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (lockAlreadyEnabled) "ادامه با قفل فعال" else "فعال‌سازی قفل",
            fontWeight = FontWeight.SemiBold,
        )
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onSkip,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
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
    onSuffixChange: (String) -> Unit,
    onBalanceChange: (String) -> Unit,
    onSmsSenderIdsChange: (String) -> Unit,
    onAddSender: (String) -> Unit,
    onSyncChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onRetrySync: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    if (state.savedAccount) {
        AccountSavedStep(state = state, onRetrySync = onRetrySync, onContinue = onContinue)
        return
    }

    val detectedBank = remember(state.cardNumber) { IranianBanks.detect(state.cardNumber) }

    StepHeader(
        icon = Icons.Outlined.CreditCard,
        title = "اولین حساب",
        body = "کارت بانکی اصلی‌تان را اضافه کنید. با وارد کردن ۶ رقم اول، بانک خودکار تشخیص داده " +
            "می‌شود. اگر شناسهٔ فرستنده را وارد کنید، پیامک‌های بانکی همان حساب خودکار ثبت می‌شوند.",
    )

    BankCard(
        account = Account(
            bankName = detectedBank?.nameFa ?: "بانک",
            cardNumber = state.cardNumber,
            balanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L,
            colorHex = detectedBank?.colorHex ?: "#00695C",
        ),
        onClick = {},
    )
    if (detectedBank != null) {
        Spacer(Modifier.height(8.dp))
        BankBadge(bankName = detectedBank.nameFa, colorHex = detectedBank.colorHex)
    }
    Spacer(Modifier.height(16.dp))

    OutlinedTextField(
        value = state.cardNumber,
        onValueChange = onCardNumberChange,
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
                    ?: "شماره کارت ۱۶ رقمی یکی از بانک‌های پشتیبانی‌شده.",
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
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
                },
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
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
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        value = state.smsSenderIdsInput,
        onValueChange = onSmsSenderIdsChange,
        label = { Text("شناسهٔ فرستندهٔ پیامک (اختیاری)") },
        placeholder = { Text("مثلاً 0983 000 9417") },
        minLines = 1,
        maxLines = 3,
        supportingText = {
            Text(
                "شناسهٔ پیامک بانک را وارد کنید تا پیامک‌های همان حساب خودکار ثبت شوند؛ " +
                    "چند شناسه را با کاما جدا کنید.",
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )

    val suggestedSenders = BankSmsSenders.suggestionsFor(detectedBank?.nameFa.orEmpty())
    if (suggestedSenders.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "پیشنهادی (از پیامک‌های خودتان تأیید کنید):",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestedSenders.forEach { sender ->
                AssistChip(
                    onClick = { onAddSender(sender) },
                    label = { Text(sender) },
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "همگام‌سازی پیامک‌های قبلی",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = if (hasSmsPermission) {
                    "پیامک‌های بانکی موجود در گوشی یک‌بار بررسی و ثبت می‌شوند."
                } else {
                    "برای این کار یک‌بار اجازهٔ خواندن پیامک لازم است. رد کردن آن ثبت دستی را محدود نمی‌کند."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = state.syncSms,
            onCheckedChange = onSyncChange,
        )
    }

    state.error?.let {
        Spacer(Modifier.height(8.dp))
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Spacer(Modifier.height(16.dp))
    Button(
        onClick = onSave,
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
                text = if (state.syncSms) "ثبت حساب و همگام‌سازی" else "ثبت حساب و ادامه",
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onSkip,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text("فعلاً رد کن")
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("بازگشت") }
}

@Composable
private fun AccountSavedStep(
    state: OnboardingUiState,
    onRetrySync: () -> Unit,
    onContinue: () -> Unit,
) {
    StepHeader(
        icon = Icons.Outlined.CheckCircle,
        title = "حساب ثبت شد",
        body = "حساب اول با موفقیت اضافه شد.",
    )
    Spacer(Modifier.height(4.dp))

    when {
        state.isSyncing -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "در حال بررسی پیامک‌های بانکی…",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "بسته به تعداد پیامک‌های گوشی ممکن است چند لحظه طول بکشد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.syncError != null -> {
            Text(
                text = state.syncError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRetrySync,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تلاش دوباره")
            }
        }

        state.syncSummary != null -> {
            Text(
                text = state.syncSummary.toPersianSummary(),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "بعداً هم می‌توانید از «تنظیمات» همگام‌سازی کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Spacer(Modifier.height(24.dp))
    Button(
        onClick = onContinue,
        enabled = !state.isSyncing,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text("ادامه", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReadyStep(
    name: String,
    hadExistingAccounts: Boolean,
    skippedAccount: Boolean,
    onFinished: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(82.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "همه چیز آماده است",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (name.isBlank()) {
                "حساب‌یار آماده استفاده است."
            } else {
                "«${name.trim()}» عزیز، حساب‌یار آماده است."
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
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
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onFinished,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("ورود به حساب‌یار", fontWeight = FontWeight.SemiBold)
        }
    }
}
