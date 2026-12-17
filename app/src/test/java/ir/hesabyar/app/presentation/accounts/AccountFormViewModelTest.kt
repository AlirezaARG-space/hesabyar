package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.SavedStateHandle
import ir.hesabyar.app.data.sms.InboxSms
import ir.hesabyar.app.domain.bank.IranianBanks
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
        inbox = FakeSmsInboxSource(listOf(melliSms))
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
}
