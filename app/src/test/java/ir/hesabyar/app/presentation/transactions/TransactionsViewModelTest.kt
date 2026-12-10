package ir.hesabyar.app.presentation.transactions

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val currentMonthTimestamp = JalaliDate.today().startOfDayMillis()
    private val oldTimestamp = JalaliDate(1402, 8, 10).startOfDayMillis()

    private suspend fun repository(vararg timestamps: Long): FakeTransactionRepository {
        val repository = FakeTransactionRepository()
        timestamps.forEachIndexed { index, timestamp ->
            repository.add(
                Transaction(
                    accountId = 1L,
                    type = if (index % 2 == 0) TransactionType.INCOME else TransactionType.EXPENSE,
                    amountRials = 1_000_000L,
                    timestamp = timestamp,
                ),
            )
        }
        return repository
    }

    @Test
    fun `default view keeps the selected month`() = runTest {
        val viewModel = TransactionsViewModel(
            transactionRepository = repository(currentMonthTimestamp, oldTimestamp),
            preferencesRepository = FakePreferencesRepository(),
        )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(1, state.totalCount)
        assertTrue(!state.showAllMonths)
    }

    @Test
    fun `all-months mode shows historical imports too`() = runTest {
        val viewModel = TransactionsViewModel(
            transactionRepository = repository(currentMonthTimestamp, oldTimestamp),
            preferencesRepository = FakePreferencesRepository(),
        )

        viewModel.toggleAllMonths()
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(2, state.totalCount)
        assertTrue(state.showAllMonths)
        assertEquals("همه ماه‌ها", state.monthLabel)
    }

    @Test
    fun `leaving all-months mode restores the month label`() = runTest {
        val viewModel = TransactionsViewModel(
            transactionRepository = repository(currentMonthTimestamp, oldTimestamp),
            preferencesRepository = FakePreferencesRepository(),
        )

        viewModel.toggleAllMonths()
        viewModel.toggleAllMonths()
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(1, state.totalCount)
        assertEquals(JalaliDate.today().formatMonthYear(), state.monthLabel)
    }
}
