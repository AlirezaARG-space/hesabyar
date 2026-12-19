package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.SavedStateHandle
import ir.hesabyar.app.data.sms.InboxSms
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.domain.usecase.LoadSmsSenderCandidatesUseCase
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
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
class AccountFormViewModelTest {

    private lateinit var repository: FakeAccountRepository
    private lateinit var inbox: FakeSmsInboxSource
    private lateinit var viewModel: AccountFormViewModel

    private val melliSms = InboxSms(
        address = "9830009417",
        body = "بانک ملی ایران\nبرداشت: 1,500,000 ریال\nمانده: 45,200,000 ریال",
        date = 1_731_000_000_000L,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeAccountRepository()
        inbox = FakeSmsInboxSource(
            listOf(
                melliSms,
                melliSms.copy(date = 1_731_000_100_000L),
                melliSms.copy(date = 1_731_000_200_000L),
            ),
        )
        viewModel = AccountFormViewModel(
            savedStateHandle = SavedStateHandle(),
            accountRepository = repository,
            preferencesRepository = FakePreferencesRepository(),
            saveAccount = SaveAccountUseCase(repository),
            loadSmsSenderCandidates = LoadSmsSenderCandidatesUseCase(inbox, UnconfinedTestDispatcher()),
        )
        viewModel.onCardNumberChange("6037991234567890")
        viewModel.onSmsSenderIdsChange("09830009417")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `account number input keeps only five digits`() {
        viewModel.onAccountNumberChange("۱۲۳۴۵۶")

        assertEquals("12345", viewModel.uiState.value.accountNumber)
    }

    @Test
    fun `saving without the five digit suffix is rejected`() = runTest {
        viewModel.onAccountNumberChange("5432")

        viewModel.save()

        assertEquals(0, repository.addCalls)
        assertFalse(viewModel.uiState.value.isSaving)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `saving without any SMS sender is rejected`() = runTest {
        viewModel.onSmsSenderIdsChange("")
        viewModel.onAccountNumberChange("54321")

        viewModel.save()

        assertEquals(0, repository.addCalls)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `saving with the suffix stores the account`() = runTest {
        viewModel.onAccountNumberChange("54321")

        viewModel.save()

        assertEquals(1, repository.addCalls)
        assertEquals("54321", repository.stored().single().accountNumber)
        assertNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.saved)
    }

    @Test
    fun `card-less account is saved after choosing a bank, without a card number`() = runTest {
        viewModel.onCardNumberChange("")
        viewModel.onBankSelected(IranianBanks.byName("بانک ملت")!!)
        viewModel.onAccountNumberChange("54321")

        viewModel.save()

        assertEquals(1, repository.addCalls)
        val saved = repository.stored().single()
        assertEquals("", saved.cardNumber)
        assertEquals("بانک ملت", saved.bankName)
        assertEquals("#E53935", saved.colorHex)
        assertTrue(viewModel.uiState.value.saved)
    }

    @Test
    fun `card-less account without a chosen bank is rejected`() = runTest {
        val freshRepository = FakeAccountRepository()
        val fresh = AccountFormViewModel(
            savedStateHandle = SavedStateHandle(),
            accountRepository = freshRepository,
            preferencesRepository = FakePreferencesRepository(),
            saveAccount = SaveAccountUseCase(freshRepository),
            loadSmsSenderCandidates = LoadSmsSenderCandidatesUseCase(inbox, UnconfinedTestDispatcher()),
        )
        fresh.onSmsSenderIdsChange("09830009417")
        fresh.onAccountNumberChange("54321")

        fresh.save()

        assertEquals(0, freshRepository.addCalls)
        assertNotNull(fresh.uiState.value.error)
    }

    @Test
    fun `choosing a bank keeps the bank when the card field stays empty`() {
        viewModel.onCardNumberChange("")
        viewModel.onBankSelected(IranianBanks.byName("بانک سامان")!!)

        val state = viewModel.uiState.value
        assertEquals("بانک سامان", state.bankName)
        assertEquals("#1565C0", state.colorHex)
    }

    @Test
    fun `sender picker scan loads bank senders found in the inbox`() = runTest {
        viewModel.refreshSenderCandidates()

        val state = viewModel.uiState.value
        assertTrue(state.candidatesLoaded)
        assertFalse(state.isLoadingCandidates)
        assertEquals(1, state.senderCandidates.size)
        assertEquals("بانک ملی ایران", state.senderCandidates.single().bankName)
        assertEquals("9830009417", state.senderCandidates.single().sender)
        assertEquals(1, inbox.reads)
    }

    @Test
    fun `selected senders can be added and removed`() {
        viewModel.addSmsSender("9830001111")
        assertEquals(listOf("09830009417", "9830001111"), viewModel.uiState.value.let {
            ir.hesabyar.app.domain.sms.SmsSenderIds.parse(it.smsSenderIdsInput)
        })

        viewModel.removeSmsSender("09830009417")
        assertEquals(
            listOf("9830001111"),
            ir.hesabyar.app.domain.sms.SmsSenderIds.parse(
                viewModel.uiState.value.smsSenderIdsInput,
            ),
        )
    }

    private fun freshViewModel(
        prefs: FakePreferencesRepository = FakePreferencesRepository(),
        repo: FakeAccountRepository = FakeAccountRepository(),
        accountId: Long? = null,
    ) = AccountFormViewModel(
        savedStateHandle = if (accountId == null) {
            SavedStateHandle()
        } else {
            SavedStateHandle(mapOf("accountId" to accountId))
        },
        accountRepository = repo,
        preferencesRepository = prefs,
        saveAccount = SaveAccountUseCase(repo),
        loadSmsSenderCandidates = LoadSmsSenderCandidatesUseCase(inbox, UnconfinedTestDispatcher()),
    )

    @Test
    fun `a current account stores its overdraft ceiling and annual rate`() = runTest {
        viewModel.onAccountNumberChange("54321")
        viewModel.onOverdraftLimitChange("50,000,000")
        viewModel.onOverdraftRateChange("۲۴٫۵")

        viewModel.save()

        val saved = repository.stored().single()
        assertEquals(AccountType.CURRENT, saved.accountType)
        assertEquals(500_000_000L, saved.overdraftLimitRials)
        assertEquals(2450, saved.overdraftRateBps)
        assertTrue(viewModel.uiState.value.saved)
    }

    @Test
    fun `a non-current account ignores entered overdraft fields and stores no ceiling`() = runTest {
        viewModel.onAccountNumberChange("54321")
        viewModel.onOverdraftLimitChange("50000000")
        viewModel.onAccountTypeChange(AccountType.SHORT_TERM)

        viewModel.save()

        val saved = repository.stored().single()
        assertEquals(AccountType.SHORT_TERM, saved.accountType)
        assertEquals(0L, saved.overdraftLimitRials)
        assertEquals(2400, saved.overdraftRateBps)
    }

    @Test
    fun `an out-of-range overdraft rate is rejected`() {
        viewModel.onAccountNumberChange("54321")
        viewModel.onOverdraftRateChange("100.01")

        viewModel.save()

        assertEquals(0, repository.addCalls)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `the income profile suggests an editable overdraft ceiling`() = runTest {
        val prefs = FakePreferencesRepository(
            initialIncomeType = IncomeType.FIXED_SALARY,
            initialMonthlyIncomeRials = 200_000_000L,
        )
        val repo = FakeAccountRepository()
        val vm = freshViewModel(prefs = prefs, repo = repo)
        vm.onCardNumberChange("6037991234567890")
        vm.onSmsSenderIdsChange("09830009417")
        vm.onAccountNumberChange("54321")

        // 3 × 200,000,000 Rials = 600,000,000 Rials = 60,000,000 Toman.
        assertEquals(600_000_000L, vm.uiState.value.suggestedOverdraftLimitRials)
        assertEquals("", vm.uiState.value.overdraftLimitInput)

        vm.applySuggestedOverdraftLimit()
        assertEquals("60000000", vm.uiState.value.overdraftLimitInput)

        vm.save()

        assertEquals(600_000_000L, repo.stored().single().overdraftLimitRials)
    }

    @Test
    fun `a freelancer profile suggests one month of income`() {
        val prefs = FakePreferencesRepository(
            initialIncomeType = IncomeType.FLEXIBLE,
            initialMonthlyIncomeRials = 150_000_000L,
        )
        val vm = freshViewModel(prefs = prefs)

        vm.applySuggestedOverdraftLimit()

        // 150,000,000 Rials = 15,000,000 Toman.
        assertEquals("15000000", vm.uiState.value.overdraftLimitInput)
        assertEquals(150_000_000L, vm.uiState.value.parsedOverdraftLimitRials)
    }

    @Test
    fun `editing a current account keeps its negative balance and overdraft settings`() = runTest {
        val debt = Account(
            id = 7L,
            bankName = "بانک ملی ایران",
            cardNumber = "6037991234567890",
            accountNumber = "54321",
            balanceRials = -4_000_000L,
            smsSenderIds = listOf("09830009417"),
            colorHex = "#B71C1C",
            accountType = AccountType.CURRENT,
            overdraftLimitRials = 100_000_000L,
            overdraftRateBps = 2400,
        )
        val repo = FakeAccountRepository(listOf(debt))
        val vm = freshViewModel(repo = repo, accountId = 7L)

        assertEquals(AccountType.CURRENT, vm.uiState.value.accountType)
        assertEquals("10000000", vm.uiState.value.overdraftLimitInput)
        assertEquals("24", vm.uiState.value.overdraftRateInput)

        // Only the credit ceiling changes; the untouched negative balance stays exact.
        vm.onOverdraftLimitChange("12000000")
        vm.save()

        assertEquals(0, vm.uiState.value.error?.let { 1 } ?: 0)
        val updated = repo.stored().single()
        assertEquals(-4_000_000L, updated.balanceRials)
        assertEquals(120_000_000L, updated.overdraftLimitRials)
    }

    @Test
    fun `switching a negative account to qarz is rejected with a clear error`() = runTest {
        val debt = Account(
            id = 7L,
            bankName = "بانک ملی ایران",
            cardNumber = "6037991234567890",
            accountNumber = "54321",
            balanceRials = -4_000_000L,
            smsSenderIds = listOf("09830009417"),
            colorHex = "#B71C1C",
            accountType = AccountType.CURRENT,
            overdraftLimitRials = 10_000_000L,
        )
        val repo = FakeAccountRepository(listOf(debt))
        val vm = freshViewModel(repo = repo, accountId = 7L)

        vm.onAccountTypeChange(AccountType.QARZ_AL_HASANEH)
        vm.save()

        assertEquals(0, repo.updateCalls)
        assertNotNull(vm.uiState.value.error)
    }
}
