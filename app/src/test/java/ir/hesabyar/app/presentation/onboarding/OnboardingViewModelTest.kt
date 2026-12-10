package ir.hesabyar.app.presentation.onboarding

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncRunner
import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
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

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        accounts = FakeAccountRepository()
        preferences = FakePreferencesRepository()
        syncCalls = 0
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
    )

    @Test
    fun `an empty name keeps the first step`() {
        val viewModel = viewModel()

        viewModel.continueFromName()

        assertEquals(OnboardingStep.NAME, viewModel.uiState.value.step)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a name is persisted before the security step`() {
        val viewModel = viewModel()

        viewModel.onNameChange("علی")
        viewModel.continueFromName()

        assertEquals(OnboardingStep.SECURITY, viewModel.uiState.value.step)
        assertEquals("علی", preferences.userName.value)
    }

    @Test
    fun `a fresh install continues to the first account step`() {
        val viewModel = viewModel()

        viewModel.onNameChange("سارا")
        viewModel.continueFromName()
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

        viewModel.onNameChange("رضا")
        viewModel.continueFromName()
        viewModel.finishSecurityStep(lockEnabled = false)

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertTrue(viewModel.uiState.value.hasExistingAccounts)
        assertEquals(0, accounts.addCalls)
        assertFalse(preferences.onboardingCompleted.value)
    }

    @Test
    fun `an invalid card is rejected without storing an account`() = runTest {
        val viewModel = viewModel()

        viewModel.onNameChange("مینا")
        viewModel.continueFromName()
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

        viewModel.onNameChange("نگار")
        viewModel.continueFromName()
        viewModel.configureLock("secret6", biometric = false, pattern = null)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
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

        viewModel.onNameChange("بهرام")
        viewModel.continueFromName()
        viewModel.configureLock("secret6", biometric = false, pattern = null)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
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
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.backToSecurity()
        assertEquals(OnboardingStep.SECURITY, viewModel.uiState.value.step)
    }

    @Test
    fun `the first account stores sender ids and syncs before continuing`() = runTest {
        val viewModel = viewModel()

        viewModel.onNameChange("لیلا")
        viewModel.continueFromName()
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

        viewModel.onNameChange("حسین")
        viewModel.continueFromName()
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onAccountSuffixChange("54321")
        viewModel.saveFirstAccount(syncSms = false)

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertEquals(1, accounts.addCalls)
        assertEquals(0, syncCalls)
    }

    @Test
    fun `skipping the account step reaches ready without adding an account`() {
        val viewModel = viewModel()

        viewModel.onNameChange("مریم")
        viewModel.continueFromName()
        viewModel.finishSecurityStep(lockEnabled = false)
        viewModel.skipAccount()

        assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        assertTrue(viewModel.uiState.value.skippedAccount)
        assertEquals(0, accounts.addCalls)
        assertEquals(0, syncCalls)
    }
}

