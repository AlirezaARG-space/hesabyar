package ir.hesabyar.app.presentation.onboarding

import ir.hesabyar.app.presentation.theme.appTextFieldColors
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
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.accentTone
import androidx.compose.foundation.shape.RoundedCornerShape
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.presentation.components.ThemeModeButton
import ir.hesabyar.app.presentation.components.toPersianSummary
import ir.hesabyar.app.presentation.security.AppLockSetupDialog
import ir.hesabyar.app.presentation.security.BiometricAuthenticator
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
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val biometricsAvailable = remember(context) { BiometricAuthenticator.isBiometricAvailable(context) }
    var showLockSetup by remember { mutableStateOf(false) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                ThemeModeButton(
                    mode = themeMode,
                    onClick = { viewModel.setThemeMode(themeMode.next()) },
                )
            }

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

                OnboardingStep.INCOME -> IncomeStep(
                    state = state,
                    onIncomeTypeChange = viewModel::onIncomeTypeChange,
                    onIncomeInputChange = viewModel::onIncomeInputChange,
                    onContinue = viewModel::continueFromIncome,
                    onBack = viewModel::backToName,
                )

                OnboardingStep.SECURITY -> SecurityStep(
                    lockAlreadyEnabled = state.lockEnabled,
                    biometricsAvailable = biometricsAvailable,
                    onEnableLock = { showLockSetup = true },
                    onSkip = { viewModel.finishSecurityStep(false) },
                    onBack = viewModel::backToIncome,
                )

                OnboardingStep.ACCOUNT -> FirstAccountStep(
                    state = state,
                    hasSmsPermission = hasSmsPermission,
                    onCardNumberChange = viewModel::onCardNumberChange,
                    onBankSelected = viewModel::onBankSelected,
                    onAccountTypeChange = viewModel::onAccountTypeChange,
                    onOverdraftLimitChange = viewModel::onOverdraftLimitChange,
                    onOverdraftRateChange = viewModel::onOverdraftRateChange,
                    onApplySuggestion = viewModel::applySuggestedOverdraftLimit,
                    onSuffixChange = viewModel::onAccountSuffixChange,
                    onBalanceChange = viewModel::onBalanceChange,
                    onSmsSenderIdsChange = viewModel::onSmsSenderIdsChange,
                    onRefreshCandidates = viewModel::refreshSenderCandidates,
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

    if (showLockSetup) {
        AppLockSetupDialog(
            title = "Ù‚ÙÙ„ Ø­Ø³Ø§Ø¨â€ŒÛŒØ§Ø±",
            description = "Ø¨Ø±Ø§ÛŒ Ù‚ÙÙ„ Ø¨Ø±Ù†Ø§Ù…Ù‡ ÛŒÚ© Ø±Ù…Ø² ØªØ¹ÛŒÛŒÙ† Ú©Ù†ÛŒØ¯. Ø±Ù…Ø² Ø§Ø¬Ø¨Ø§Ø±ÛŒ Ø§Ø³Øª Ùˆ ÙÙ‚Ø· Ø¨Ù‡â€ŒØµÙˆØ±Øª Ù‡Ø´ " +
                "Ø°Ø®ÛŒØ±Ù‡ Ù…ÛŒâ€ŒØ´ÙˆØ¯Ø› Ø§Ø«Ø± Ø§Ù†Ú¯Ø´Øª Ùˆ Ø§Ù„Ú¯Ùˆ Ù…ÛŒØ§Ù†Ø¨Ø±Ù‡Ø§ÛŒ Ø§Ø®ØªÛŒØ§Ø±ÛŒâ€ŒØ§Ù†Ø¯.",
            submitLabel = "ÙØ¹Ø§Ù„â€ŒØ³Ø§Ø²ÛŒ Ù‚ÙÙ„",
            biometricAvailable = biometricsAvailable,
            onDismiss = { showLockSetup = false },
            onSubmit = { password, biometric, pattern ->
                if (viewModel.configureLock(password, biometric, pattern)) {
                    showLockSetup = false
                }
            },
        )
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(4.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(108.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(56.dp),
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Ø¨Ù‡ Ø­Ø³Ø§Ø¨â€ŒÛŒØ§Ø± Ø®ÙˆØ´ Ø¢Ù…Ø¯ÛŒØ¯",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Ø¯ÙØªØ± Ù…Ø§Ù„ÛŒ Ø´Ø®ØµÛŒ Ø´Ù…Ø§Ø› Ø³Ø§Ø¯Ù‡ØŒ Ø¢ÙÙ„Ø§ÛŒÙ† Ùˆ Ú©Ø§Ù…Ù„Ø§Ù‹ Ø±ÙˆÛŒ Ù‡Ù…ÛŒÙ† Ú¯ÙˆØ´ÛŒ.",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        WelcomeBullet("Ù¾ÛŒØ§Ù…Ú©â€ŒÙ‡Ø§ÛŒ Ø¨Ø§Ù†Ú©ÛŒ Ø®ÙˆØ¯Ú©Ø§Ø± Ø¨Ù‡ ØªØ±Ø§Ú©Ù†Ø´ ØªØ¨Ø¯ÛŒÙ„ Ù…ÛŒâ€ŒØ´ÙˆÙ†Ø¯")
        WelcomeBullet("Ø¯Ø±Ø¢Ù…Ø¯ØŒ Ù‡Ø²ÛŒÙ†Ù‡ Ùˆ Ù…Ø§Ù†Ø¯Ù‡Ù” Ù‡Ø± Ú©Ø§Ø±Øª Ø¬Ø¯Ø§ Ù…Ø­Ø§Ø³Ø¨Ù‡ Ù…ÛŒâ€ŒØ´ÙˆØ¯")
        WelcomeBullet("Ù‡ÛŒÚ† Ø¯Ø§Ø¯Ù‡â€ŒØ§ÛŒ Ø§Ø² Ú¯ÙˆØ´ÛŒ Ø´Ù…Ø§ Ø®Ø§Ø±Ø¬ Ù†Ù…ÛŒâ€ŒØ´ÙˆØ¯")
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Ø¨Ø±Ø§ÛŒ Ø´Ø±ÙˆØ¹ØŒ Ø§Ø³Ù…ÛŒ Ú©Ù‡ Ø¯ÙˆØ³Øª Ø¯Ø§Ø±ÛŒØ¯ Ø¯Ø± Ø¨Ø±Ù†Ø§Ù…Ù‡ Ø¨Ø¨ÛŒÙ†ÛŒØ¯ Ø±Ø§ Ø¨Ù†ÙˆÛŒØ³ÛŒØ¯.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            colors = appTextFieldColors(),
            value = name,
            onValueChange = onNameChange,
            label = { Text("Ù†Ø§Ù… Ø´Ù…Ø§") },
            placeholder = { Text("Ù…Ø«Ù„Ø§Ù‹ Ø¹Ù„ÛŒ") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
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
            Text("Ø´Ø±ÙˆØ¹ Ú©Ù†ÛŒÙ…", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WelcomeBullet(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun IncomeStep(
    state: OnboardingUiState,
    onIncomeTypeChange: (IncomeType) -> Unit,
    onIncomeInputChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    StepHeader(
        icon = Icons.Outlined.Payments,
        title = "Ø¯Ø±Ø¢Ù…Ø¯ Ø´Ù…Ø§",
        body = "Ú©Ø§Ø±Ù…Ù†Ø¯ Ø¨Ø§ Ø­Ù‚ÙˆÙ‚ Ø«Ø§Ø¨Øª Ù‡Ø³ØªÛŒØ¯ ÛŒØ§ Ø¢Ø²Ø§Ø¯Ú©Ø§Ø± Ø¨Ø§ Ø¯Ø±Ø¢Ù…Ø¯ Ù…ØªØºÛŒØ±ØŸ Ø§ÛŒÙ† Ù¾Ø§Ø³Ø® ÙÙ‚Ø· Ø¨Ø±Ø§ÛŒ Ù¾ÛŒØ´Ù†Ù‡Ø§Ø¯ " +
            "Ø³Ù‚Ù Ø§Ø¶Ø§ÙÙ‡ Ø¨Ø±Ø¯Ø§Ø´Øª Ø­Ø³Ø§Ø¨ Ø¬Ø§Ø±ÛŒ Ø±ÙˆÛŒ Ù‡Ù…ÛŒÙ† Ú¯ÙˆØ´ÛŒ Ø°Ø®ÛŒØ±Ù‡ Ù…ÛŒâ€ŒØ´ÙˆØ¯ Ùˆ Ù‡Ø± ÙˆÙ‚Øª Ø®ÙˆØ§Ø³ØªÛŒØ¯ Ø§Ø² " +
            "Â«ØªÙ†Ø¸ÛŒÙ…Ø§ØªÂ» ØªØºÛŒÛŒØ±Ø´ Ù…ÛŒâ€ŒØ¯Ù‡ÛŒØ¯.",
    )
    Text(
        text = "Ù†ÙˆØ¹ Ø¯Ø±Ø¢Ù…Ø¯",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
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
                },
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(
                    icon = if (type == IncomeType.FIXED_SALARY) {
                        Icons.Outlined.Work
                    } else {
                        Icons.Outlined.LaptopMac
                    },
                    accent = accent,
                    size = 38.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = type.labelFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) tone.content else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = type.descriptionFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    IncomeType.FIXED_SALARY -> "Ø­Ù‚ÙˆÙ‚ Ø«Ø§Ø¨Øª Ù…Ø§Ù‡Ø§Ù†Ù‡ (${state.amountUnit.labelFa})"
                    IncomeType.FLEXIBLE -> "Ù…ÛŒØ§Ù†Ú¯ÛŒÙ† Ø¯Ø±Ø¢Ù…Ø¯ Ù…Ø§Ù‡Ø§Ù†Ù‡ (${state.amountUnit.labelFa})"
                    null -> "Ø¯Ø±Ø¢Ù…Ø¯ Ù…Ø§Ù‡Ø§Ù†Ù‡ (${state.amountUnit.labelFa})"
                },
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
                            "Ù¾ÛŒØ´Ù†Ù‡Ø§Ø¯ Ø³Ù‚Ù Ø§Ø¶Ø§ÙÙ‡ Ø¨Ø±Ø¯Ø§Ø´Øª: ${privateMoney(suggestion, state.amountUnit)} " +
                                "(${OverdraftPolicy.suggestionFactorFa(state.incomeType)}) â€” Ù‚Ø§Ø¨Ù„ ÙˆÛŒØ±Ø§ÛŒØ´ Ø¯Ø± Ù…Ø±Ø­Ù„Ù‡Ù” Ø¨Ø¹Ø¯"
                        } else {
                            "Ù…Ø¨Ù„Øº Ø¯Ø±Ø¢Ù…Ø¯ ÙÙ‚Ø· Ø¨Ø±Ø§ÛŒ Ù¾ÛŒØ´Ù†Ù‡Ø§Ø¯ Ø³Ù‚Ù Ø§Ø¶Ø§ÙÙ‡ Ø¨Ø±Ø¯Ø§Ø´Øª Ø§Ø³ØªÙØ§Ø¯Ù‡ Ù…ÛŒâ€ŒØ´ÙˆØ¯."
                        },
                    )
                }

                else -> Text("Ø§ÛŒÙ† Ù…Ø¨Ù„Øº ÙÙ‚Ø· Ø¨Ø±Ø§ÛŒ Ù¾ÛŒØ´Ù†Ù‡Ø§Ø¯ Ø³Ù‚Ù Ø§Ø¶Ø§ÙÙ‡ Ø¨Ø±Ø¯Ø§Ø´Øª Ø§Ø³Øª Ùˆ Ø¯Ø± Ú¯Ø²Ø§Ø±Ø´â€ŒÙ‡Ø§ Ù†Ù…Ø§ÛŒØ´ Ø¯Ø§Ø¯Ù‡ Ù†Ù…ÛŒâ€ŒØ´ÙˆØ¯.")
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )

    state.error?.let { error ->
        Spacer(Modifier.height(10.dp))
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Spacer(Modifier.height(18.dp))
    Button(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text("Ø§Ø¯Ø§Ù…Ù‡", fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("Ø¨Ø§Ø²Ú¯Ø´Øª") }
}

@Composable
private fun SecurityStep(
    lockAlreadyEnabled: Boolean,
    biometricsAvailable: Boolean,
    onEnableLock: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    StepHeader(
        icon = Icons.Outlined.Shield,
        title = "Ù…Ø­Ø§ÙØ¸Øª Ø§Ø² Ø§Ø·Ù„Ø§Ø¹Ø§Øª",
        body = "Ø­Ø³Ø§Ø¨â€ŒÛŒØ§Ø± Ø¨Ø§ ÛŒÚ© Ø±Ù…Ø² Ù…Ø®ØµÙˆØµ Ø¨Ø±Ù†Ø§Ù…Ù‡ Ù‚ÙÙ„ Ù…ÛŒâ€ŒØ´ÙˆØ¯. Ø±Ù…Ø² Ø§Ø¬Ø¨Ø§Ø±ÛŒ Ø§Ø³Øª Ùˆ ÙÙ‚Ø· Ø¨Ù‡â€ŒØµÙˆØ±Øª Ù‡Ø´ " +
            "Ø°Ø®ÛŒØ±Ù‡ Ù…ÛŒâ€ŒØ´ÙˆØ¯. Ø§Ø«Ø± Ø§Ù†Ú¯Ø´Øª/Ú†Ù‡Ø±Ù‡ Ùˆ Ø§Ù„Ú¯Ùˆ Ù…ÛŒØ§Ù†Ø¨Ø±Ù‡Ø§ÛŒ Ø§Ø®ØªÛŒØ§Ø±ÛŒ Ø¨Ø±Ø§ÛŒ ÙˆØ±ÙˆØ¯ Ø³Ø±ÛŒØ¹â€ŒØªØ±Ù†Ø¯.",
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
                    text = if (lockAlreadyEnabled) "Ù‚ÙÙ„ Ø§Ø² Ù‚Ø¨Ù„ ÙØ¹Ø§Ù„ Ø§Ø³Øª" else "Ù‚ÙÙ„ Ø¨Ø±Ù†Ø§Ù…Ù‡",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (biometricsAvailable) {
                    "Ø±Ù…Ø² Ø¨Ø±Ù†Ø§Ù…Ù‡ Ø±ÙˆØ´ Ø§ØµÙ„ÛŒ Ø§Ø³ØªØ› Ø§Ø«Ø± Ø§Ù†Ú¯Ø´Øª/Ú†Ù‡Ø±Ù‡ ÛŒØ§ Ø§Ù„Ú¯Ùˆ Ø±Ø§ Ù…ÛŒâ€ŒØªÙˆØ§Ù†ÛŒØ¯ Ù‡Ù… ÙØ¹Ø§Ù„ Ú©Ù†ÛŒØ¯."
                } else {
                    "Ø±Ù…Ø² Ø¨Ø±Ù†Ø§Ù…Ù‡ Ù‡Ù…ÛŒØ´Ù‡ Ú©Ø§Ø± Ù…ÛŒâ€ŒÚ©Ù†Ø¯. Ø§ÛŒÙ† Ø¯Ø³ØªÚ¯Ø§Ù‡ Ø­Ø³Ú¯Ø± Ø§Ø«Ø± Ø§Ù†Ú¯Ø´Øª ÛŒØ§ Ú†Ù‡Ø±Ù‡ Ù†Ø¯Ø§Ø±Ø¯Ø› " +
                        "Ø§Ù„Ú¯Ùˆ Ø§Ø®ØªÛŒØ§Ø±ÛŒ Ø§Ø³Øª."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    Button(
        onClick = onEnableLock,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (lockAlreadyEnabled) "Ø§Ø¯Ø§Ù…Ù‡ Ø¨Ø§ Ù‚ÙÙ„ ÙØ¹Ø§Ù„" else "ÙØ¹Ø§Ù„â€ŒØ³Ø§Ø²ÛŒ Ù‚ÙÙ„",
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
        Text("Ø§Ø¯Ø§Ù…Ù‡ Ø¨Ø¯ÙˆÙ† Ù‚ÙÙ„")
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("Ø¨Ø§Ø²Ú¯Ø´Øª") }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FirstAccountStep(
    state: OnboardingUiState,
    hasSmsPermission: Boolean,
    onCardNumberChange: (String) -> Unit,
    onBankSelected: (BankInfo) -> Unit,
    onAccountTypeChange: (AccountType) -> Unit,
    onOverdraftLimitChange: (String) -> Unit,
    onOverdraftRateChange: (String) -> Unit,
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
    onBack: () -> Unit,
) {
    if (state.savedAccount) {
        AccountSavedStep(state = state, onRetrySync = onRetrySync, onContinue = onContinue)
        return
    }

    val detectedFromCard = remember(state.cardNumber) { IranianBanks.detect(state.cardNumber) }
    val selectedBankName = state.bankName
    val hasValidCard = state.cardNumber.length == 16 && detectedFromCard != null
    var showBankPicker by remember { mutableStateOf(false) }

    StepHeader(
        icon = Icons.Outlined.CreditCard,
        title = "Ø§ÙˆÙ„ÛŒÙ† Ø­Ø³Ø§Ø¨",
        body = "Ø­Ø³Ø§Ø¨ Ø¨Ø§Ù†Ú©ÛŒ Ø§ØµÙ„ÛŒâ€ŒØªØ§Ù† Ø±Ø§ Ø§Ø¶Ø§ÙÙ‡ Ú©Ù†ÛŒØ¯. Ø¨Ø§ ÙˆØ§Ø±Ø¯ Ú©Ø±Ø¯Ù† Û¶ Ø±Ù‚Ù… Ø§ÙˆÙ„ Ú©Ø§Ø±ØªØŒ Ø¨Ø§Ù†Ú© Ø®ÙˆØ¯Ú©Ø§Ø± ØªØ´Ø®ÛŒØµ Ø¯Ø§Ø¯Ù‡ " +
            "Ù…ÛŒâ€ŒØ´ÙˆØ¯Ø› Ø§Ú¯Ø± Ø­Ø³Ø§Ø¨ Ú©Ø§Ø±Øª Ø¨Ø§Ù†Ú©ÛŒ Ù†Ø¯Ø§Ø±Ø¯ØŒ Ø¨Ø§Ù†Ú© Ø±Ø§ Ø§Ø² ÙÙ‡Ø±Ø³Øª Ø§Ù†ØªØ®Ø§Ø¨ Ú©Ù†ÛŒØ¯. Ø«Ø¨Øª Ø´Ù†Ø§Ø³Ù‡Ù” ÙØ±Ø³ØªÙ†Ø¯Ù‡Ù” " +
            "Ù¾ÛŒØ§Ù…Ú© Ø¨Ø±Ø§ÛŒ Ø«Ø¨Øª Ø®ÙˆØ¯Ú©Ø§Ø± ØªØ±Ø§Ú©Ù†Ø´â€ŒÙ‡Ø§ Ø§Ù„Ø²Ø§Ù…ÛŒ Ø§Ø³Øª.",
    )

    if (selectedBankName != null) {
        BankCard(
            account = Account(
                bankName = selectedBankName,
                cardNumber = state.cardNumber,
                accountNumber = state.accountSuffix.ifBlank { null },
                balanceRials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit) ?: 0L,
                colorHex = state.colorHex,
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
                    text = "Ù¾ÛŒØ´â€ŒÙ†Ù…Ø§ÛŒØ´ Ú©Ø§Ø±Øª",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (selectedBankName != null) {
        Spacer(Modifier.height(8.dp))
        BankBadge(bankName = selectedBankName, colorHex = state.colorHex)
    }
    Spacer(Modifier.height(16.dp))

    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.cardNumber,
        onValueChange = onCardNumberChange,
        label = { Text("Ø´Ù…Ø§Ø±Ù‡ Ú©Ø§Ø±Øª") },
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
                        "Ø§Ú¯Ø± Ø­Ø³Ø§Ø¨ Ú©Ø§Ø±Øª Ø¨Ø§Ù†Ú©ÛŒ Ù†Ø¯Ø§Ø±Ø¯ØŒ Ø®Ø§Ù„ÛŒ Ø¨Ú¯Ø°Ø§Ø±ÛŒØ¯ Ùˆ Ø¨Ø§Ù†Ú© Ø±Ø§ Ø§Ù†ØªØ®Ø§Ø¨ Ú©Ù†ÛŒØ¯."
                    detectedFromCard != null -> detectedFromCard.nameFa
                    state.cardNumber.length == 16 ->
                        "Ø´Ù…Ø§Ø±Ù‡ Ú©Ø§Ø±Øª Û±Û¶ Ø±Ù‚Ù…ÛŒ ÛŒÚ©ÛŒ Ø§Ø² Ø¨Ø§Ù†Ú©â€ŒÙ‡Ø§ÛŒ Ù¾Ø´ØªÛŒØ¨Ø§Ù†ÛŒâ€ŒØ´Ø¯Ù‡ Ø±Ø§ ÙˆØ§Ø±Ø¯ Ú©Ù†ÛŒØ¯."
                    else -> "Ø¨Ø§ ÙˆØ§Ø±Ø¯ Ú©Ø±Ø¯Ù† Û¶ Ø±Ù‚Ù… Ø§ÙˆÙ„ØŒ Ø¨Ø§Ù†Ú© Ø®ÙˆØ¯Ú©Ø§Ø± ØªØ´Ø®ÛŒØµ Ø¯Ø§Ø¯Ù‡ Ù…ÛŒâ€ŒØ´ÙˆØ¯."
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
            "Ø¨Ø§Ù†Ú© Ø§Ø² Ø±ÙˆÛŒ Ø´Ù…Ø§Ø±Ù‡ Ú©Ø§Ø±Øª ØªØ´Ø®ÛŒØµ Ø¯Ø§Ø¯Ù‡ Ø´Ø¯."
        } else {
            "Ø¨Ø±Ø§ÛŒ Ø­Ø³Ø§Ø¨â€ŒÙ‡Ø§ÛŒÛŒ Ú©Ù‡ Ú©Ø§Ø±Øª Ø¨Ø§Ù†Ú©ÛŒ Ù†Ø¯Ø§Ø±Ù†Ø¯ØŒ Ø¨Ø§Ù†Ú© Ø±Ø§ Ø§Ø² Ø§ÛŒÙ† ÙÙ‡Ø±Ø³Øª Ø§Ù†ØªØ®Ø§Ø¨ Ú©Ù†ÛŒØ¯."
        },
        onClick = { showBankPicker = true },
        modifier = Modifier.padding(top = 10.dp),
    )
    Spacer(Modifier.height(14.dp))

    AccountTypeSelector(
        selected = state.accountType,
        onSelect = onAccountTypeChange,
    )

    if (state.accountType == AccountType.CURRENT) {
        Spacer(Modifier.height(12.dp))
        OverdraftFields(
            limitInput = state.overdraftLimitInput,
            onLimitChange = onOverdraftLimitChange,
            rateInput = state.overdraftRateInput,
            onRateChange = onOverdraftRateChange,
            suggestionRials = state.suggestedOverdraftLimitRials,
            suggestionFactorFa = state.suggestionFactorFa,
            onApplySuggestion = onApplySuggestion,
            onOpenSimulator = null,
            unit = state.amountUnit,
        )
    }
    Spacer(Modifier.height(12.dp))

    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.accountSuffix,
        onValueChange = onSuffixChange,
        label = { Text("Ûµ Ø±Ù‚Ù… Ø¢Ø®Ø± Ø´Ù…Ø§Ø±Ù‡ Ø­Ø³Ø§Ø¨") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        isError = state.accountSuffix.isNotEmpty() && state.accountSuffix.length != 5,
        supportingText = {
            Text(
                if (state.accountSuffix.isNotEmpty() && state.accountSuffix.length != 5) {
                    "Ø´Ù…Ø§Ø±Ù‡ Ø­Ø³Ø§Ø¨ Ø¨Ø§ÛŒØ¯ Ûµ Ø±Ù‚Ù… Ø¨Ø§Ø´Ø¯."
                } else {
                    "Ù‡Ù…Ø§Ù† Ûµ Ø±Ù‚Ù…ÛŒ Ú©Ù‡ Ø¯Ø± Ù¾ÛŒØ§Ù…Ú© Ø¨Ø§Ù†Ú© Ø¨Ø¹Ø¯ Ø§Ø² Â«Ø´Ù…Ø§Ø±Ù‡ Ø­Ø³Ø§Ø¨Â» Ù…ÛŒâ€ŒØ¢ÛŒØ¯."
                },
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        colors = appTextFieldColors(),
        value = state.balanceInput,
        onValueChange = onBalanceChange,
        label = { Text("Ù…ÙˆØ¬ÙˆØ¯ÛŒ ÙØ¹Ù„ÛŒ (${state.amountUnit.labelFa}) â€” Ø§Ø®ØªÛŒØ§Ø±ÛŒ") },
        suffix = { Text(state.amountUnit.labelFa) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = ThousandsSeparatorVisualTransformation(),
        supportingText = {
            val rials = MoneyFormatter.parseToRials(state.balanceInput, state.amountUnit)
            if (rials != null && rials > 0L) {
                AmountWordsPreview(amountRials = rials, unit = state.amountUnit)
            } else {
                Text("Ù…ÛŒâ€ŒØªÙˆØ§Ù†ÛŒØ¯ Ø®Ø§Ù„ÛŒ Ø¨Ú¯Ø°Ø§Ø±ÛŒØ¯ Ùˆ Ø¨Ø¹Ø¯Ø§Ù‹ Ø§Ø² ØªØ±Ø§Ú©Ù†Ø´â€ŒÙ‡Ø§ ØªÙ†Ø¸ÛŒÙ… Ú©Ù†ÛŒØ¯.")
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(10.dp))

    SmsSenderSelector(
        selectedInput = state.smsSenderIdsInput,
        onInputChange = onSmsSenderIdsChange,
        candidates = state.senderCandidates,
        candidatesLoaded = state.candidatesLoaded,
        isLoadingCandidates = state.isLoadingCandidates,
        onLoadCandidates = onRefreshCandidates,
    )

    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Ù‡Ù…Ú¯Ø§Ù…â€ŒØ³Ø§Ø²ÛŒ Ù¾ÛŒØ§Ù…Ú©â€ŒÙ‡Ø§ÛŒ Ù‚Ø¨Ù„ÛŒ",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = if (hasSmsPermission) {
                    "Ù¾ÛŒØ§Ù…Ú©â€ŒÙ‡Ø§ÛŒ Ø¨Ø§Ù†Ú©ÛŒ Ù…ÙˆØ¬ÙˆØ¯ Ø¯Ø± Ú¯ÙˆØ´ÛŒ ÛŒÚ©â€ŒØ¨Ø§Ø± Ø¨Ø±Ø±Ø³ÛŒ Ùˆ Ø«Ø¨Øª Ù…ÛŒâ€ŒØ´ÙˆÙ†Ø¯."
                } else {
                    "Ø¨Ø±Ø§ÛŒ Ø§ÛŒÙ† Ú©Ø§Ø± ÛŒÚ©â€ŒØ¨Ø§Ø± Ø§Ø¬Ø§Ø²Ù‡Ù” Ø®ÙˆØ§Ù†Ø¯Ù† Ù¾ÛŒØ§Ù…Ú© Ù„Ø§Ø²Ù… Ø§Ø³Øª. Ø±Ø¯ Ú©Ø±Ø¯Ù† Ø¢Ù† Ø«Ø¨Øª Ø¯Ø³ØªÛŒ Ø±Ø§ Ù…Ø­Ø¯ÙˆØ¯ Ù†Ù…ÛŒâ€ŒÚ©Ù†Ø¯."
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
                text = if (state.syncSms) "Ø«Ø¨Øª Ø­Ø³Ø§Ø¨ Ùˆ Ù‡Ù…Ú¯Ø§Ù…â€ŒØ³Ø§Ø²ÛŒ" else "Ø«Ø¨Øª Ø­Ø³Ø§Ø¨ Ùˆ Ø§Ø¯Ø§Ù…Ù‡",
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
        Text("ÙØ¹Ù„Ø§Ù‹ Ø±Ø¯ Ú©Ù†")
    }
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = onBack) { Text("Ø¨Ø§Ø²Ú¯Ø´Øª") }

    if (showBankPicker) {
        BankPickerDialog(
            selectedBankName = selectedBankName,
            onDismiss = { showBankPicker = false },
            onSelect = { bank ->
                onBankSelected(bank)
                showBankPicker = false
            },
        )
    }
}

@Composable
private fun AccountSavedStep(
    state: OnboardingUiState,
    onRetrySync: () -> Unit,
    onContinue: () -> Unit,
) {
    StepHeader(
        icon = Icons.Outlined.CheckCircle,
        title = "Ø­Ø³Ø§Ø¨ Ø«Ø¨Øª Ø´Ø¯",
        body = "Ø­Ø³Ø§Ø¨ Ø§ÙˆÙ„ Ø¨Ø§ Ù…ÙˆÙÙ‚ÛŒØª Ø§Ø¶Ø§ÙÙ‡ Ø´Ø¯.",
    )
    Spacer(Modifier.height(4.dp))

    when {
        state.isSyncing -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Ø¯Ø± Ø­Ø§Ù„ Ø¨Ø±Ø±Ø³ÛŒ Ù¾ÛŒØ§Ù…Ú©â€ŒÙ‡Ø§ÛŒ Ø¨Ø§Ù†Ú©ÛŒâ€¦",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ø¨Ø³ØªÙ‡ Ø¨Ù‡ ØªØ¹Ø¯Ø§Ø¯ Ù¾ÛŒØ§Ù…Ú©â€ŒÙ‡Ø§ÛŒ Ú¯ÙˆØ´ÛŒ Ù…Ù…Ú©Ù† Ø§Ø³Øª Ú†Ù†Ø¯ Ù„Ø­Ø¸Ù‡ Ø·ÙˆÙ„ Ø¨Ú©Ø´Ø¯.",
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
                Text("ØªÙ„Ø§Ø´ Ø¯ÙˆØ¨Ø§Ø±Ù‡")
            }
        }

        state.syncSummary != null -> {
            Text(
                text = state.syncSummary.toPersianSummary(),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ø¨Ø¹Ø¯Ø§Ù‹ Ù‡Ù… Ù…ÛŒâ€ŒØªÙˆØ§Ù†ÛŒØ¯ Ø§Ø² Â«ØªÙ†Ø¸ÛŒÙ…Ø§ØªÂ» Ù‡Ù…Ú¯Ø§Ù…â€ŒØ³Ø§Ø²ÛŒ Ú©Ù†ÛŒØ¯.",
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
        Text("Ø§Ø¯Ø§Ù…Ù‡", fontWeight = FontWeight.SemiBold)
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
            text = "Ù‡Ù…Ù‡ Ú†ÛŒØ² Ø¢Ù…Ø§Ø¯Ù‡ Ø§Ø³Øª",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (name.isBlank()) {
                "Ø­Ø³Ø§Ø¨â€ŒÛŒØ§Ø± Ø¢Ù…Ø§Ø¯Ù‡ Ø§Ø³ØªÙØ§Ø¯Ù‡ Ø§Ø³Øª."
            } else {
                "Â«${name.trim()}Â» Ø¹Ø²ÛŒØ²ØŒ Ø­Ø³Ø§Ø¨â€ŒÛŒØ§Ø± Ø¢Ù…Ø§Ø¯Ù‡ Ø§Ø³Øª."
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                hadExistingAccounts ->
                    "Ø­Ø³Ø§Ø¨â€ŒÙ‡Ø§ÛŒ Ù‚Ø¨Ù„ÛŒ Ø´Ù…Ø§ Ø­ÙØ¸ Ø´Ø¯Ù‡â€ŒØ§Ù†Ø¯. Ø§Ø² Ø¯Ø§Ø´Ø¨ÙˆØ±Ø¯ Ù…ÛŒâ€ŒØªÙˆØ§Ù†ÛŒØ¯ ØªØ±Ø§Ú©Ù†Ø´â€ŒÙ‡Ø§ Ø±Ø§ Ø¨Ø¨ÛŒÙ†ÛŒØ¯."

                skippedAccount ->
                    "Ø¨Ø¹Ø¯Ø§Ù‹ Ù…ÛŒâ€ŒØªÙˆØ§Ù†ÛŒØ¯ Ø§Ø² Ø¨Ø®Ø´ Â«Ø­Ø³Ø§Ø¨â€ŒÙ‡Ø§Â» Ø§ÙˆÙ„ÛŒÙ† Ú©Ø§Ø±Øª Ø¨Ø§Ù†Ú©ÛŒâ€ŒØªØ§Ù† Ø±Ø§ Ø§Ø¶Ø§ÙÙ‡ Ú©Ù†ÛŒØ¯."

                else ->
                    "Ø­Ø³Ø§Ø¨ Ø§ÙˆÙ„ Ø«Ø¨Øª Ø´Ø¯. Ø§Ø² Ø§ÛŒÙ† Ø¨Ù‡ Ø¨Ø¹Ø¯ Ù…ÛŒâ€ŒØªÙˆØ§Ù†ÛŒØ¯ ØªØ±Ø§Ú©Ù†Ø´ØŒ Ø§Ù†ØªÙ‚Ø§Ù„ Ùˆ ØªØ­Ù„ÛŒÙ„â€ŒÙ‡Ø§ Ø±Ø§ Ø¨Ø¨ÛŒÙ†ÛŒØ¯."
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
            Text("ÙˆØ±ÙˆØ¯ Ø¨Ù‡ Ø­Ø³Ø§Ø¨â€ŒÛŒØ§Ø±", fontWeight = FontWeight.SemiBold)
        }
    }
}
