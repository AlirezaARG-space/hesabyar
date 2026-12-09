package ir.hesabyar.app.presentation.accounts

import androidx.lifecycle.SavedStateHandle
import ir.hesabyar.app.domain.usecase.SaveAccountUseCase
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
class AccountFormViewModelTest {

    private lateinit var repository: FakeAccountRepository
    private lateinit var viewModel: AccountFormViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeAccountRepository()
        viewModel = AccountFormViewModel(
            savedStateHandle = SavedStateHandle(),
            accountRepository = repository,
            preferencesRepository = FakePreferencesRepository(),
            saveAccount = SaveAccountUseCase(repository),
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
    fun `saving with the suffix stores the account`() = runTest {
        viewModel.onAccountNumberChange("54321")

        viewModel.save()

        assertEquals(1, repository.addCalls)
        assertEquals("54321", repository.stored().single().accountNumber)
        assertNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.saved)
    }
}
