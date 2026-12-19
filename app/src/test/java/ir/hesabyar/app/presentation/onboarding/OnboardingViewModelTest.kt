package ir.hesabyar.app.presentation.onboarding

import ir.hesabyar.app.data.sms.InboxSms
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.domain.usecase.LoadSmsSenderCandidatesUseCase
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncRunner
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeSmsInboxSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private lateinit var accounts: FakeAccountRepository
    private lateinit var preferences: FakePreferencesRepository
    private var syncCalls = 0
    private var inboxMessages: List<InboxSms> = emptyList()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        accounts = FakeAccountRepository()
        preferences = FakePreferencesRepository()
        syncCalls = 0
        inboxMessages = emptyList()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = OnboardingViewModel(
        accountRepository = accounts,
        preferencesRepository = preferences,
        saveAccount = SaveAccountUseCase(accounts),
        syncRunner = SmsSyncRunner {
            syncCalls++
            SmsSyncSummary(scanned = 3, inserted = 2)
        },
        loadSmsSenderCandidates = LoadSmsSenderCandidatesUseCase(FakeSmsInboxSource(inboxMessages), UnconfinedTestDispatcher()),
    )

    private fun enterIncome(viewModel: OnboardingViewModel, name: String) {
        viewModel.onNameChange(name)
        viewModel.continueFromName()
        viewModel.onIncomeTypeChange(IncomeType.FIXED_SALARY)
        viewModel.onIncomeInputChange("20000000")
        viewModel.continueFromIncome()
    }

    @Test
    fun `an empty name keeps the first step`() {
        val viewModel = viewModel()

        viewModel.continueFromName()

        assertEquals(OnboardingStep.NAME, viewModel.uiState.value.step)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a name is persisted before the income step`() {
        val viewModel = viewModel()

        viewModel.onNameChange("علی")
        viewModel.continueFromName()

        assertEquals(OnboardingStep.INCOME, viewModel.uiState.value.step)
        assertEquals("علی", preferences.userName.value)
    }

    @Test
    fun `the income step requires a type and a positive amount`() {
        val viewModel = viewModel()

        viewModel.onNameChange("علی")
        viewModel.continueFromName()
        viewModel.continueFromIncome()
        assertEquals(OnboardingStep.INCOME, viewModel.uiState.value.step)
        assertNotNull(viewModel.uiState.value.error)

        viewModel.onIncomeTypeChange(IncomeType.FLEXIBLE)
        viewModel.onIncomeInputChange("0")
        viewModel.continueFromIncome()
        assertEquals(OnboardingStep.INCOME, viewModel.uiState.value.step)

        viewModel.onIncomeInputChange("15000000")
        viewModel.continueFromIncome()
        assertEquals(OnboardingStep.SECURITY, viewModel.uiState.value.step)
        // 1× average monthly income for a freelancer, pre-filled as an editable suggestion.
        assertEquals("15000000", viewModel.uiState.value.overdraftLimitInput)
        assertEquals(150_000_000L, viewModel.uiState.value.parsedOverdraftLimitRials)
    }

    @Test
    fun `a fixed salary suggests three months of overdraft credit in Rials`() {
        val viewModel = viewModel()

        viewModel.onNameChange("علی")
        viewModel.continueFromName()
        viewModel.onIncomeTypeChange(IncomeType.FIXED_SALARY)
        viewModel.onIncomeInputChange("20000000") // 20,000,000 Toman
        viewModel.continueFromIncome()

        assertEquals(OnboardingStep.SECURITY, viewModel.uiState.value.step)
        // 3 × 200,000,000 Rials = 600,000,000 Rials = 60,000,000 Toman shown in the form.
        assertEquals("60000000", viewModel.uiState.value.overdraftLimitInput)
        assertEquals(600_000_000L, viewModel.uiState.value.parsedOverdraftLimitRials)
    }

    @Test
    fun `the income profile is saved when onboarding finishes`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "نگار")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        // The suggested ceiling can be replaced or cleared (0 = no overdraft).
        viewModel.onOverdraftLimitChange("")
        viewModel.saveFirstAccount()
        viewModel.finishOnboarding()

        assertEquals(IncomeType.FIXED_SALARY, preferences.incomeType.value)
        assertEquals(200_000_000L, preferences.monthlyIncomeRials.value)
        assertEquals(0L, accounts.stored().single().overdraftLimitRials)
        assertEquals(AccountType.CURRENT, accounts.stored().single().accountType)
    }

    @Test
    fun `a non-current first account stores its type without an overdraft limit`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "سینا")
        viewModel.onAccountTypeChange(AccountType.QARZ_AL_HASANEH)
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        viewModel.saveFirstAccount()

        val stored = accounts.stored().single()
        assertEquals(AccountType.QARZ_AL_HASANEH, stored.accountType)
        assertEquals(0L, stored.overdraftLimitRials)
    }

    @Test
    fun `a fresh install continues to the first account step`() {
        val viewModel = viewModel()

        enterIncome(viewModel, "سارا")
        viewModel.configureLock("secret6", biometric = false, pattern = null)

        assertEquals(OnboardingStep.ACCOUNT, viewModel.uiState.value.step)
        // The lock is applied only at the final step, never mid-flow.
        assertFalse(preferences.appLockEnabled.value)
        assertFalse(preferences.onboardingCompleted.value)
    }

    @Test
    fun `the lock is configured with password and optional pattern only at finish`() = runTest {
        val viewModel = viewModel()

        viewModel.onNameChange("سحر")
        viewModel.continueFromName()
        assertTrue(
            viewModel.configureLock(
                password = "secret6",
                biometric = true,
                pattern = listOf(0, 1, 2, 5),
            ),
        )

        assertEquals(OnboardingStep.ACCOUNT, viewModel.uiState.value.step)
        // Nothing is persisted before the final confirmation.
        assertFalse(preferences.appLockEnabled.value)
        assertFalse(preferences.appPasswordConfigured.value)

        viewModel.finishOnboarding()

        assertTrue(preferences.appLockEnabled.value)
        assertTrue(preferences.appPasswordConfigured.value)
        assertTrue(preferences.verifyAppLockPassword("secret6"))
        assertTrue(preferences.verifyAppLockPattern(listOf(0, 1, 2, 5)))
        assertTrue(preferences.biometricUnlockEnabled.value)
    }

    @Test
    fun `an invalid lock password is rejected and the step does not move`() {
        val viewModel = viewModel()

        viewModel.onNameChange("سحر")
        viewModel.continueFromName()
        viewModel.onIncomeTypeChange(IncomeType.FIXED_SALARY)
        viewModel.onIncomeInputChange("20000000")
        viewModel.continueFromIncome()
        assertFalse(
            viewModel.configureLock(
                password = "123",
                biometric = false,
                pattern = listOf(0, 1, 2, 5),
            ),
        )

        assertEquals(OnboardingStep.SECURITY, viewModel.uiState.value.step)
        assertFalse(preferences.appLockEnabled.value)
    }

    @Test
    fun `an existing install skips account creation`() = runTest {
        accounts = FakeAccountRepository(
            listOf(
                Account(
                    id = 1L,
                    bankName = "بانک ملی ایران",
                    cardNumber = "6037991234567890",
                    accountNumber = "54321",
                    balanceRials = 10_000_000L,
                    colorHex = "#B71C1C",
                ),
            ),
        )
        val viewModel = viewModel()

        enterIncome(viewModel, "رضا")
        viewModel.finishSecurityStep(lockEnabled = false)

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertTrue(viewModel.uiState.value.hasExistingAccounts)
        assertEquals(0, accounts.addCalls)
        assertFalse(preferences.onboardingCompleted.value)
    }

    @Test
    fun `an invalid card is rejected without storing an account`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "مینا")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("1234")
        viewModel.onAccountSuffixChange("54321")
        viewModel.saveFirstAccount()

        assertEquals(OnboardingStep.ACCOUNT, viewModel.uiState.value.step)
        assertEquals(0, accounts.addCalls)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `the first account is stored and the flow reaches ready`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "نگار")
        viewModel.configureLock("secret6", biometric = false, pattern = null)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        viewModel.onBalanceChange("100000")
        viewModel.saveFirstAccount()

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertEquals(1, accounts.addCalls)
        val stored = accounts.stored().single()
        assertEquals("54321", stored.accountNumber)
        assertEquals("بانک ملی ایران", stored.bankName)
        assertTrue(stored.balanceRials > 0L)
        assertNull(viewModel.uiState.value.error)
        // Completion happens only after the user taps the final button.
        assertFalse(preferences.onboardingCompleted.value)
    }

    @Test
    fun `finishing marks onboarding complete and never touches the account list`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "بهرام")
        viewModel.configureLock("secret6", biometric = false, pattern = null)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        viewModel.saveFirstAccount()

        viewModel.finishOnboarding()

        assertTrue(preferences.onboardingCompleted.value)
        assertTrue(preferences.appLockEnabled.value)
        assertEquals("بهرام", preferences.userName.value)
        assertEquals(1, accounts.addCalls)
    }

    @Test
    fun `back navigation returns to the previous step`() {
        val viewModel = viewModel()

        viewModel.onNameChange("آرش")
        viewModel.continueFromName()
        viewModel.backToName()
        assertEquals(OnboardingStep.NAME, viewModel.uiState.value.step)

        viewModel.continueFromName()
        assertEquals(OnboardingStep.INCOME, viewModel.uiState.value.step)
        viewModel.onIncomeTypeChange(IncomeType.FLEXIBLE)
        viewModel.onIncomeInputChange("10000000")
        viewModel.continueFromIncome()
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.backToSecurity()
        assertEquals(OnboardingStep.SECURITY, viewModel.uiState.value.step)

        viewModel.backToIncome()
        assertEquals(OnboardingStep.INCOME, viewModel.uiState.value.step)
    }

    @Test
    fun `the first account stores sender ids and syncs before continuing`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "لیلا")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417, BankMelli")
        viewModel.saveFirstAccount(syncSms = true)

        val state = viewModel.uiState.value
        assertEquals(OnboardingStep.ACCOUNT, state.step)
        assertTrue(state.savedAccount)
        assertEquals(1, syncCalls)
        assertEquals(3, state.syncSummary?.scanned)
        assertEquals(2, state.syncSummary?.inserted)
        assertEquals(
            listOf("09830009417", "BankMelli"),
            accounts.stored().single().smsSenderIds,
        )

        viewModel.continueAfterAccount()

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertEquals(1, accounts.addCalls)
    }

    @Test
    fun `a denied permission saves the account without syncing`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "حسین")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        viewModel.saveFirstAccount(syncSms = false)

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertEquals(1, accounts.addCalls)
        assertEquals(0, syncCalls)
    }

    @Test
    fun `skipping the account step reaches ready without adding an account`() {
        val viewModel = viewModel()

        enterIncome(viewModel, "مریم")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.skipAccount()

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertTrue(viewModel.uiState.value.skippedAccount)
        assertEquals(0, accounts.addCalls)
        assertEquals(0, syncCalls)
    }

    @Test
    fun `saving the first account without an SMS sender id is rejected`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "علی")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.saveFirstAccount()

        assertEquals(OnboardingStep.ACCOUNT, viewModel.uiState.value.step)
        assertEquals(0, accounts.addCalls)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a card-less first account is saved after choosing a bank`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "علی")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onBankSelected(IranianBanks.byName("بانک ملت")!!)
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        viewModel.saveFirstAccount()

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        val stored = accounts.stored().single()
        assertEquals("", stored.cardNumber)
        assertEquals("بانک ملت", stored.bankName)
        assertEquals("#E53935", stored.colorHex)
        assertEquals(listOf("09830009417"), stored.smsSenderIds)
    }

    @Test
    fun `a card-less first account without a chosen bank is rejected`() = runTest {
        val viewModel = viewModel()

        enterIncome(viewModel, "علی")
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onAccountSuffixChange("54321")
        viewModel.onSmsSenderIdsChange("09830009417")
        viewModel.saveFirstAccount()

        assertEquals(OnboardingStep.ACCOUNT, viewModel.uiState.value.step)
        assertEquals(0, accounts.addCalls)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `sender candidates are loaded from the inbox for the picker`() = runTest {
        inboxMessages = listOf(
            InboxSms(
                address = "9830009417",
                body = "بانک ملی ایران\nبرداشت: 1,500,000 ریال\nمانده: 45,200,000 ریال",
                date = 1_731_000_000_000L,
            ),
            InboxSms(
                address = "9830009417",
                body = "بانک ملی ایران\nبرداشت: 1,500,000 ریال\nمانده: 45,200,000 ریال",
                date = 1_731_000_100_000L,
            ),
            InboxSms(
                address = "9830009417",
                body = "بانک ملی ایران\nبرداشت: 1,500,000 ریال\nمانده: 45,200,000 ریال",
                date = 1_731_000_200_000L,
            ),
        )
        val viewModel = viewModel()

        viewModel.refreshSenderCandidates()

        val state = viewModel.uiState.value
        assertTrue(state.candidatesLoaded)
        assertEquals(1, state.senderCandidates.size)
        assertEquals("بانک ملی ایران", state.senderCandidates.single().bankName)
        assertEquals("9830009417", state.senderCandidates.single().sender)
    }

    @Test
    fun `picking a sender candidate from the GUI stores it as a sender id`() = runTest {
        val viewModel = viewModel()

        val current = SmsSenderIds.parse(viewModel.uiState.value.smsSenderIdsInput)
        viewModel.onSmsSenderIdsChange((current + "9830009417").joinToString(", "))

        assertEquals(listOf("9830009417"), SmsSenderIds.parse(viewModel.uiState.value.smsSenderIdsInput))
    }
}
