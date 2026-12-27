package ir.hesabyar.app.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.BankInfo
import ir.hesabyar.app.domain.model.DEFAULT_OVERDRAFT_RATE_BPS
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.model.SmsSenderCandidate
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.security.LockSecret
import ir.hesabyar.app.domain.security.LockSecretHasher
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.domain.usecase.LoadSmsSenderCandidatesUseCase
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncRunner
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OnboardingStep {
    NAME,
    INCOME,
    SECURITY,
    ACCOUNT,
    READY,
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.NAME,
    val name: String = "",
    val lockEnabled: Boolean = false,
    /** Employment/income style asked after the name; needed for the overdraft suggestion. */
    val incomeType: IncomeType? = null,
    val incomeInput: String = "",
    val cardNumber: String = "",
    /** Bank detected from the card BIN or chosen manually for card-less accounts. */
    val bankName: String? = null,
    val colorHex: String = "#00695C",
    val accountType: AccountType = AccountType.CURRENT,
    val overdraftLimitInput: String = "",
    val accountSuffix: String = "",
    val balanceInput: String = "",
    val smsSenderIdsInput: String = "",
    val senderCandidates: List<SmsSenderCandidate> = emptyList(),
    val candidatesLoaded: Boolean = false,
    val isLoadingCandidates: Boolean = false,
    val syncSms: Boolean = true,
    val amountUnit: AmountUnit = AmountUnit.TOMAN,
    val isSaving: Boolean = false,
    val isSyncing: Boolean = false,
    val syncSummary: SmsSyncSummary? = null,
    val syncError: String? = null,
    val savedAccount: Boolean = false,
    val skippedAccount: Boolean = false,
    val hasExistingAccounts: Boolean = false,
    val error: String? = null,
) {
    /** Fixed salary or average flexible income as entered, in Rials. */
    val monthlyIncomeRials: Long
        get() = MoneyFormatter.parseToRials(incomeInput, amountUnit) ?: 0L

    val suggestedOverdraftLimitRials: Long
        get() = OverdraftPolicy.suggestedLimitRials(incomeType, monthlyIncomeRials)

    val suggestionFactorFa: String
        get() = OverdraftPolicy.suggestionFactorFa(incomeType)

    val parsedOverdraftLimitRials: Long
        get() = if (overdraftLimitInput.isBlank()) {
            0L
        } else {
            MoneyFormatter.parseToRials(overdraftLimitInput, amountUnit) ?: 0L
        }

    val progress: Float
        get() = when (step) {
            OnboardingStep.NAME -> 0.10f
            OnboardingStep.INCOME -> 0.30f
            OnboardingStep.SECURITY -> 0.54f
            OnboardingStep.ACCOUNT -> 0.78f
            OnboardingStep.READY -> 1f
        }
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val preferencesRepository: PreferencesRepository,
    private val saveAccount: SaveAccountUseCase,
    private val syncRunner: SmsSyncRunner,
    private val loadSmsSenderCandidates: LoadSmsSenderCandidatesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            lockEnabled = preferencesRepository.appLockEnabled.value,
            amountUnit = preferencesRepository.amountUnit.value,
        ),
    )
    val uiState = _uiState.asStateFlow()

    val themeMode = preferencesRepository.themeMode

    fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    /** Prepared in memory and persisted only at the final step, so the lock never trips mid-flow. */
    private var pendingPasswordSecret: LockSecret? = null
    private var pendingPatternSecret: LockSecret? = null
    private var pendingBiometric = false
    private var overdraftLimitEdited = false

    init {
        viewModelScope.launch {
            val count = runCatching { accountRepository.countAccounts() }.getOrDefault(0)
            _uiState.update { it.copy(hasExistingAccounts = count > 0) }
        }
        viewModelScope.launch {
            preferencesRepository.amountUnit.collect { unit ->
                _uiState.update { it.copy(amountUnit = unit) }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value.take(MAX_NAME_LENGTH), error = null) }
    }

    fun continueFromName() {
        val name = _uiState.value.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(error = "نام خود را وارد کنید.") }
            return
        }
        // Persist the greeting early so a killed process does not lose it.
        preferencesRepository.setUserName(name)
        _uiState.update { it.copy(step = OnboardingStep.INCOME, error = null) }
    }

    fun onIncomeTypeChange(type: IncomeType) {
        _uiState.update { it.copy(incomeType = type, error = null) }
    }

    fun onIncomeInputChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(incomeInput = digits, error = null) }
    }

    /** Validates the income step and moves on to security; pre-fills the suggested credit limit. */
    fun continueFromIncome() {
        val state = _uiState.value
        if (state.incomeType == null) {
            _uiState.update { it.copy(error = "نوع درآمد را انتخاب کنید.") }
            return
        }
        val incomeRials = MoneyFormatter.parseToRials(state.incomeInput, state.amountUnit)
        if (incomeRials == null || incomeRials <= 0L) {
            _uiState.update { it.copy(error = "مبلغ درآمد ماهانه را وارد کنید.") }
            return
        }
        val suggestion = OverdraftPolicy.suggestedLimitRials(state.incomeType, incomeRials)
        val limitInput = if (!overdraftLimitEdited && suggestion > 0L) {
            MoneyFormatter.toUnitValue(suggestion, state.amountUnit)
                .takeIf { it > 0L }?.toString().orEmpty()
        } else {
            state.overdraftLimitInput
        }
        _uiState.update {
            it.copy(step = OnboardingStep.SECURITY, overdraftLimitInput = limitInput, error = null)
        }
    }

    fun backToIncome() {
        _uiState.update { it.copy(step = OnboardingStep.INCOME, error = null) }
    }

    /**
     * Hashes the chosen credentials in memory and moves on to the account step. They are
     * persisted only by [finishOnboarding]; enabling the lock earlier would show the launch
     * gate before the final confirmation.
     */
    fun configureLock(password: String, biometric: Boolean, pattern: List<Int>?): Boolean {
        if (!LockSecretHasher.isValidPassword(password)) return false
        val patternSecret = if (pattern != null) {
            LockSecretHasher.createPattern(pattern) ?: return false
        } else {
            null
        }
        pendingPasswordSecret = LockSecretHasher.create(password)
        pendingPatternSecret = patternSecret
        pendingBiometric = biometric
        _uiState.update { it.copy(lockEnabled = true, error = null) }
        moveAfterSecurity()
        return true
    }

    /**
     * Applies the lock choice and moves on. Existing installs already have an account, so the
     * "first account" step is skipped instead of creating a duplicate.
     */
    fun finishSecurityStep(lockEnabled: Boolean) {
        if (!lockEnabled) {
            pendingPasswordSecret = null
            pendingPatternSecret = null
            pendingBiometric = false
        }
        // Deferred until [finishOnboarding]: enabling the lock mid-flow would trip the
        // launch gate before the final confirmation and could be bypassed by killing the app.
        _uiState.update { it.copy(lockEnabled = lockEnabled) }
        moveAfterSecurity()
    }

    private fun moveAfterSecurity() {
        viewModelScope.launch {
            val hasAccounts = runCatching { accountRepository.countAccounts() }.getOrDefault(0) > 0
            if (hasAccounts) {
                _uiState.update { it.copy(step = OnboardingStep.READY, hasExistingAccounts = true) }
            } else {
                _uiState.update { it.copy(step = OnboardingStep.ACCOUNT) }
            }
        }
    }

    fun backToName() {
        _uiState.update { it.copy(step = OnboardingStep.NAME, error = null) }
    }

    fun backToSecurity() {
        _uiState.update { it.copy(step = OnboardingStep.SECURITY, error = null) }
    }

    /** Called by the final \"ready\" button; flips the flag the composition root observes. */
    fun finishOnboarding() {
        val state = _uiState.value
        preferencesRepository.setUserName(state.name.trim())
        if (state.incomeType != null) {
            preferencesRepository.setIncomeProfile(state.incomeType, state.monthlyIncomeRials)
        }
        if (state.lockEnabled) {
            val passwordSecret = pendingPasswordSecret
            if (passwordSecret != null) {
                preferencesRepository.setAppLockPassword(passwordSecret)
                preferencesRepository.setAppLockPattern(pendingPatternSecret)
                preferencesRepository.setBiometricUnlockEnabled(pendingBiometric)
                preferencesRepository.setAppLockEnabled(true)
            } else if (preferencesRepository.appPasswordConfigured.value) {
                // Existing install with the lock already configured: keep the same credentials.
                preferencesRepository.setAppLockEnabled(true)
            }
        } else {
            preferencesRepository.setAppLockEnabled(false)
        }
        pendingPasswordSecret = null
        pendingPatternSecret = null
        pendingBiometric = false
        preferencesRepository.setOnboardingCompleted(true)
    }

    fun onCardNumberChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(16)
        val detected = IranianBanks.detect(digits)
        _uiState.update { state ->
            state.copy(
                cardNumber = digits,
                bankName = detected?.nameFa ?: state.bankName,
                colorHex = detected?.colorHex ?: state.colorHex,
                error = null,
            )
        }
    }

    /** Manual bank choice for accounts that have no card number to auto-detect the bank from. */
    fun onBankSelected(bank: BankInfo) {
        _uiState.update {
            it.copy(bankName = bank.nameFa, colorHex = bank.colorHex, error = null)
        }
    }

    /** Scans the inbox for bank sender IDs to offer in the picker sheet. */
    fun refreshSenderCandidates() {
        if (_uiState.value.isLoadingCandidates) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCandidates = true) }
            val candidates = runCatching { loadSmsSenderCandidates() }.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    senderCandidates = candidates,
                    candidatesLoaded = true,
                    isLoadingCandidates = false,
                )
            }
        }
    }

    fun onAccountTypeChange(type: AccountType) {
        _uiState.update { state ->
            val switchingToCash = type == AccountType.CASH && state.accountType != AccountType.CASH
            val switchingFromCash = type != AccountType.CASH && state.accountType == AccountType.CASH
            when {
                switchingToCash -> state.copy(
                    accountType = type,
                    cardNumber = "",
                    accountSuffix = "",
                    bankName = "صندوق نقد",
                    colorHex = "#0F766E",
                    smsSenderIdsInput = "",
                    syncSms = false,
                    error = null,
                )
                switchingFromCash -> state.copy(
                    accountType = type,
                    bankName = null,
                    error = null,
                )
                else -> state.copy(accountType = type, error = null)
            }
        }
    }

    fun onCashNameChange(value: String) {
        _uiState.update { it.copy(bankName = value.take(40), error = null) }
    }

    fun onColorSelected(colorHex: String) {
        _uiState.update { it.copy(colorHex = colorHex, error = null) }
    }

    fun onOverdraftLimitChange(value: String) {
        overdraftLimitEdited = true
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(overdraftLimitInput = digits, error = null) }
    }

    fun applySuggestedOverdraftLimit() {
        _uiState.update { state ->
            val suggestion = state.suggestedOverdraftLimitRials
            if (suggestion <= 0L) return@update state
            state.copy(
                overdraftLimitInput = MoneyFormatter.toUnitValue(suggestion, state.amountUnit)
                    .takeIf { it > 0L }?.toString().orEmpty(),
                error = null,
            )
        }
    }

    fun onAccountSuffixChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(ACCOUNT_SUFFIX_DIGITS)
        _uiState.update { it.copy(accountSuffix = digits, error = null) }
    }

    fun onBalanceChange(value: String) {
        val digits = PersianDigits.normalize(value).filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(balanceInput = digits, error = null) }
    }

    fun onSmsSenderIdsChange(value: String) {
        _uiState.update { it.copy(smsSenderIdsInput = value.take(400), error = null) }
    }

    /** Appends a suggested sender ID, ignoring one that is already present. */
    fun addSmsSender(sender: String) {
        _uiState.update { state ->
            val current = SmsSenderIds.parse(state.smsSenderIdsInput)
            if (current.any { SmsSenderIds.matches(it, sender) }) {
                state
            } else {
                state.copy(smsSenderIdsInput = (current + sender).joinToString(", "))
            }
        }
    }

    fun onSyncSmsChange(enabled: Boolean) {
        _uiState.update { it.copy(syncSms = enabled) }
    }

    /**
     * Saves the first account. When [syncSms] is true the flow stays on the account step,
     * imports historical bank messages and shows the summary before continuing.
     */
    fun saveFirstAccount(syncSms: Boolean = false) {
        val state = _uiState.value
        if (state.isSaving || state.savedAccount) return

        val isCash = state.accountType == AccountType.CASH
        val accountName: String
        val accountColor: String
        if (isCash) {
            val trimmed = state.bankName.orEmpty().trim()
            if (trimmed.isEmpty()) {
                _uiState.update { it.copy(error = "نام صندوق یا کیف نقد را وارد کنید.") }
                return
            }
            accountName = trimmed
            accountColor = state.colorHex.ifBlank { "#0F766E" }
        } else {
            if (state.cardNumber.isBlank() && state.bankName.isNullOrBlank()) {
                _uiState.update {
                    it.copy(error = "بانک را انتخاب کنید یا شماره کارت را وارد کنید.")
                }
                return
            }
            val bank: BankInfo? = if (state.cardNumber.isBlank()) {
                IranianBanks.byName(state.bankName.orEmpty())
            } else {
                IranianBanks.detect(state.cardNumber)
                    ?.takeIf { state.cardNumber.length == 16 }
            }
            if (bank == null) {
                _uiState.update {
                    it.copy(error = "شماره کارت ۱۶ رقمی یکی از بانک‌های پشتیبانی‌شده را وارد کنید.")
                }
                return
            }
            if (state.accountSuffix.length != ACCOUNT_SUFFIX_DIGITS) {
                _uiState.update { it.copy(error = "۵ رقم آخر شماره حساب را کامل وارد کنید.") }
                return
            }
            if (SmsSenderIds.parse(state.smsSenderIdsInput).isEmpty()) {
                _uiState.update {
                    it.copy(error = "حداقل یک شناسهٔ فرستندهٔ پیامک انتخاب کنید.")
                }
                return
            }
            if (state.accountType == AccountType.CURRENT) {
                if (state.overdraftLimitInput.isNotBlank() &&
                    MoneyFormatter.parseToRials(state.overdraftLimitInput, state.amountUnit) == null
                ) {
                    _uiState.update { it.copy(error = "سقف اضافه برداشت معتبر نیست.") }
                    return
                }
            }
            accountName = bank.nameFa
            accountColor = bank.colorHex
        }

        val shouldSyncSms = !isCash && syncSms
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val isCurrent = state.accountType == AccountType.CURRENT
                saveAccount(
                    Account(
                        bankName = accountName,
                        cardNumber = if (isCash) "" else state.cardNumber,
                        accountNumber = if (isCash) null else state.accountSuffix,
                        balanceRials = MoneyFormatter.parseToRials(
                            state.balanceInput,
                            state.amountUnit,
                        ) ?: 0L,
                        smsSenderIds = if (isCash) emptyList() else SmsSenderIds.parse(state.smsSenderIdsInput),
                        colorHex = accountColor,
                        accountType = state.accountType,
                        overdraftLimitRials = if (isCurrent) state.parsedOverdraftLimitRials else 0L,
                        overdraftRateBps = DEFAULT_OVERDRAFT_RATE_BPS,
                    ),
                )
                if (shouldSyncSms) {
                    _uiState.update { it.copy(isSaving = false, savedAccount = true) }
                    runSync()
                } else {
                    _uiState.update { it.copy(isSaving = false, step = OnboardingStep.READY) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = throwable.message ?: "ثبت حساب ناموفق بود.",
                    )
                }
            }
        }
    }

    fun continueAfterAccount() {
        _uiState.update { it.copy(step = OnboardingStep.READY) }
    }

    fun retrySync() {
        if (!_uiState.value.savedAccount || _uiState.value.isSyncing) return
        viewModelScope.launch { runSync() }
    }

    private suspend fun runSync() {
        _uiState.update { it.copy(isSyncing = true, syncError = null) }
        try {
            val summary = syncRunner()
            _uiState.update { it.copy(isSyncing = false, syncSummary = summary) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    syncError = "همگام‌سازی ناموفق بود. بعداً از تنظیمات دوباره تلاش کنید.",
                )
            }
        }
    }

    /** Leaves the account step empty; the user can add an account later from «حساب‌ها». */
    fun skipAccount() {
        _uiState.update {
            it.copy(step = OnboardingStep.READY, skippedAccount = true, error = null)
        }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 40
        const val ACCOUNT_SUFFIX_DIGITS = 5
    }
}
