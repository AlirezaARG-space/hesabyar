package ir.hesabyar.app.presentation.budgets

import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountBudgetRepository
import ir.hesabyar.app.testutil.FakeAccountRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModelTest {

    private val today = JalaliDate.today()
    private val currentMonth = today.startOfMonth()
    private val nextMonth = AnalyticsCalculator.shiftMonth(currentMonth, 1).startOfMonth()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun account(id: Long, lastFour: String, tag: String? = null) = Account(
        id = id,
        bankName = "بانک ملی ایران",
        cardNumber = "603799000000$lastFour",
        balanceRials = 5_000_000L,
        colorHex = "#123456",
        budgetTag = tag,
    )

    private suspend fun build(
        budgets: List<AccountBudget> = emptyList(),
        transactions: List<Transaction> = emptyList(),
    ): Triple<BudgetsViewModel, FakeAccountBudgetRepository, FakeAccountRepository> {
        val accounts = FakeAccountRepository(
            listOf(account(1L, "4663", tag = "حساب پس‌انداز"), account(2L, "3489")),
        )
        val budgetRepo = FakeAccountBudgetRepository(budgets)
        val transactionRepo = FakeTransactionRepository()
        transactions.forEach { transactionRepo.add(it) }
        val viewModel = BudgetsViewModel(
            accountRepository = accounts,
            budgetRepository = budgetRepo,
            transactionRepository = transactionRepo,
            preferencesRepository = FakePreferencesRepository(),
        )
        return Triple(viewModel, budgetRepo, accounts)
    }

    private fun budget(accountId: Long, amount: Long, month: JalaliDate) = AccountBudget(
        accountId = accountId,
        year = month.year,
        month = month.month,
        budgetRials = amount,
    )

    @Test
    fun `starts on this month and shows every active account`() = runTest {
        val (viewModel, _, _) = build(
            budgets = listOf(budget(1L, 3_000_000L, currentMonth)),
            transactions = listOf(
                Transaction(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 2_000_000L,
                    timestamp = today.startOfDayMillis(),
                ),
            ),
        )
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(currentMonth, state.selectedMonth)
        assertEquals(false, state.isNextMonth)
        assertEquals(2, state.rows.size)
        assertEquals(3_000_000L, state.summary.totalBudgetRials)
        assertEquals(2_000_000L, state.summary.totalSpentRials)
        assertEquals(1_000_000L, state.rows.first { it.accountId == 1L }.remainingRials)
        assertEquals("حساب پس‌انداز", state.rows.first { it.accountId == 1L }.tag)
        // The account without a limit still appears with its spend.
        assertEquals(0L, state.rows.first { it.accountId == 2L }.spentRials)
        assertNull(state.rows.first { it.accountId == 2L }.budgetRials)
    }

    @Test
    fun `next month can be planned without touching this month`() = runTest {
        val (viewModel, budgetRepo, _) = build(
            budgets = listOf(budget(1L, 3_000_000L, currentMonth)),
        )
        viewModel.uiState.first { !it.isLoading }

        viewModel.selectMonth(1)
        val planned = viewModel.uiState.first { it.isNextMonth }
        assertEquals(nextMonth, planned.selectedMonth)
        assertEquals(nextMonth.formatMonthYear(), planned.nextMonthLabel)
        assertTrue(planned.summary.rows.isEmpty())

        viewModel.saveBudget(accountId = 1L, budgetRials = 9_000_000L, tag = "حساب پس‌انداز")
        assertEquals(9_000_000L, budgetRepo.getMonth(nextMonth).single().budgetRials)
        assertEquals(3_000_000L, budgetRepo.getMonth(currentMonth).single().budgetRials)

        val afterSave = viewModel.uiState.first { it.isNextMonth && it.rows.any { row -> row.hasBudget } }
        assertTrue(afterSave.hasNextMonthBudget)
        assertEquals(0L, afterSave.summary.totalSpentRials)
    }

    @Test
    fun `clearing a next-month budget keeps the running month intact`() = runTest {
        val (viewModel, budgetRepo, _) = build(
            budgets = listOf(
                budget(1L, 3_000_000L, currentMonth),
                budget(1L, 4_000_000L, nextMonth),
            ),
        )
        viewModel.uiState.first { !it.isLoading }
        viewModel.selectMonth(1)

        viewModel.saveBudget(accountId = 1L, budgetRials = null, tag = null)

        assertTrue(budgetRepo.getMonth(nextMonth).isEmpty())
        assertEquals(3_000_000L, budgetRepo.getMonth(currentMonth).single().budgetRials)
    }

    @Test
    fun `tag can be saved for the next month without a limit`() = runTest {
        val (viewModel, _, accounts) = build()
        viewModel.uiState.first { !it.isLoading }
        viewModel.selectMonth(1)

        viewModel.saveBudget(accountId = 2L, budgetRials = null, tag = "پس‌انداز سفر")

        assertEquals("پس‌انداز سفر", accounts.getAccount(2L)?.budgetTag)
    }
}
