package ir.hesabyar.app.presentation.transactions

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeCategoryRepository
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
import org.junit.Assert.assertFalse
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

    private fun account(id: Long, bank: String, lastFour: String, balance: Long = 0L) = Account(
        id = id,
        bankName = bank,
        cardNumber = "603799000000$lastFour",
        balanceRials = balance,
        colorHex = "#123456",
    )

    private suspend fun repository(vararg transactions: Transaction): FakeTransactionRepository {
        val repository = FakeTransactionRepository()
        transactions.forEach { repository.add(it) }
        return repository
    }

    private fun income(accountId: Long, timestamp: Long, amount: Long = 1_000_000L) = Transaction(
        accountId = accountId,
        type = TransactionType.INCOME,
        amountRials = amount,
        timestamp = timestamp,
    )

    private fun expense(accountId: Long, timestamp: Long, amount: Long = 1_000_000L) = Transaction(
        accountId = accountId,
        type = TransactionType.EXPENSE,
        amountRials = amount,
        timestamp = timestamp,
    )

    private fun createViewModel(
        repository: FakeTransactionRepository,
        accounts: FakeAccountRepository = FakeAccountRepository(
            listOf(account(1L, "بانک ملی ایران", "1234")),
        ),
        categories: FakeCategoryRepository = FakeCategoryRepository(
            listOf(
                Category(id = 10L, name = "خوراک", iconName = "food", type = TransactionType.EXPENSE),
                Category(id = 20L, name = "حمل و نقل", iconName = "car", type = TransactionType.EXPENSE),
            ),
        ),
    ) = TransactionsViewModel(
        transactionRepository = repository,
        accountRepository = accounts,
        categoryRepository = categories,
        preferencesRepository = FakePreferencesRepository(),
    )

    @Test
    fun `default view keeps the selected month`() = runTest {
        val viewModel = createViewModel(
            repository(income(1L, currentMonthTimestamp), expense(1L, oldTimestamp)),
        )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(1, state.totalCount)
        assertEquals(TransactionScope.MONTH, state.scope)
    }

    @Test
    fun `all scope shows historical imports too`() = runTest {
        val viewModel = createViewModel(
            repository(income(1L, currentMonthTimestamp), expense(1L, oldTimestamp)),
        )

        viewModel.setScope(TransactionScope.ALL)
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(2, state.totalCount)
        assertEquals(TransactionScope.ALL, state.scope)
        assertEquals("همه تراکنش‌ها", state.periodLabel)
        assertFalse(state.canGoNext)
    }

    @Test
    fun `year scope keeps the whole year and excludes other years`() = runTest {
        val year = JalaliDate.today().year
        val startOfYear = JalaliDate(year, 1, 1).startOfDayMillis()
        val previousYear = JalaliDate(year - 1, 6, 1).startOfDayMillis()
        val viewModel = createViewModel(
            repository(
                income(1L, currentMonthTimestamp),
                expense(1L, startOfYear),
                income(1L, previousYear),
            ),
        )

        viewModel.setScope(TransactionScope.YEAR)
        val state = viewModel.uiState.first { it.scope == TransactionScope.YEAR && !it.isLoading }

        assertEquals(2, state.totalCount)
        assertEquals("سال ${ir.hesabyar.app.util.PersianDigits.toPersian(year)}", state.periodLabel)
    }

    @Test
    fun `selecting a card filters rows and shows that card balance`() = runTest {
        val accounts = FakeAccountRepository(
            listOf(
                account(1L, "بانک ملی ایران", "1234", balance = 3_000_000L),
                account(2L, "بانک ملی ایران", "9876", balance = 7_500_000L),
            ),
        )
        val viewModel = createViewModel(
            repository(
                income(1L, currentMonthTimestamp, amount = 1_000_000L),
                expense(2L, currentMonthTimestamp, amount = 2_000_000L),
            ),
            accounts = accounts,
        )

        viewModel.setAccount(2L)
        val state = viewModel.uiState.first { it.selectedAccountId == 2L && !it.isLoading }

        assertEquals(1, state.totalCount)
        assertEquals(2_000_000L, state.expenseRials)
        assertEquals(7_500_000L, state.balanceRials)
        assertEquals("ملی ۹۸۷۶", state.selectedAccountLabel)
    }

    @Test
    fun `clearing the card selection shows every card again`() = runTest {
        val accounts = FakeAccountRepository(
            listOf(
                account(1L, "بانک ملی ایران", "1234"),
                account(2L, "بانک ملی ایران", "9876"),
            ),
        )
        val viewModel = createViewModel(
            repository(
                income(1L, currentMonthTimestamp),
                expense(2L, currentMonthTimestamp),
            ),
            accounts = accounts,
        )

        viewModel.setAccount(1L)
        viewModel.setAccount(null)
        val state = viewModel.uiState.first { it.selectedAccountId == null && !it.isLoading }

        assertEquals(2, state.totalCount)
        assertTrue(state.selectedAccountLabel == null)
    }

    @Test
    fun `category filter narrows transactions and clears cleanly`() = runTest {
        val viewModel = createViewModel(
            repository(
                expense(1L, currentMonthTimestamp, 1_000_000L).copy(categoryId = 10L),
                expense(1L, currentMonthTimestamp + 1000L, 2_000_000L).copy(categoryId = 20L),
                income(1L, currentMonthTimestamp + 2000L, 3_000_000L).copy(categoryId = null),
            ),
        )

        viewModel.toggleCategoryFilter(10L)
        val single = viewModel.uiState.first { it.selectedCategoryIds == setOf(10L) && !it.isLoading }
        assertEquals(1, single.totalCount)

        viewModel.toggleCategoryFilter(20L)
        val both = viewModel.uiState.first { it.selectedCategoryIds == setOf(10L, 20L) && !it.isLoading }
        assertEquals(2, both.totalCount)

        viewModel.clearCategoryFilters()
        val cleared = viewModel.uiState.first { it.selectedCategoryIds.isEmpty() && !it.isLoading }
        assertEquals(3, cleared.totalCount)
    }
}
