package ir.hesabyar.app.presentation.dashboard

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountBudgetRepository
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeBucketEntryRepository
import ir.hesabyar.app.testutil.FakeDebtRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeSavingsGoalRepository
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
class DashboardViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val todayTimestamp = JalaliDate.today().startOfDayMillis()

    private fun account(
        id: Long,
        bank: String,
        lastFour: String,
        balance: Long,
        tag: String? = null,
    ) = Account(
        id = id,
        bankName = bank,
        cardNumber = "603799000000$lastFour",
        balanceRials = balance,
        colorHex = "#123456",
        budgetTag = tag,
    )

    private suspend fun buildViewModel(
        bucketEntries: List<BucketEntry> = emptyList(),
        debts: List<Debt> = emptyList(),
    ): DashboardViewModel {
        val transactions = FakeTransactionRepository()
        transactions.add(
            Transaction(
                accountId = 1L,
                type = TransactionType.INCOME,
                amountRials = 1_000_000L,
                timestamp = todayTimestamp,
            ),
        )
        transactions.add(
            Transaction(
                accountId = 2L,
                type = TransactionType.EXPENSE,
                amountRials = 2_000_000L,
                timestamp = todayTimestamp,
            ),
        )
        val accounts = FakeAccountRepository(
            listOf(
                account(1L, "بانک ملی ایران", "4663", 5_000_000L),
                account(
                    id = 2L,
                    bank = "بانک ملی ایران",
                    lastFour = "3489",
                    balance = 7_000_000L,
                    tag = "حساب پس‌انداز",
                ),
            ),
        )
        val today = JalaliDate.today()
        val budgets = FakeAccountBudgetRepository(
            listOf(
                AccountBudget(
                    accountId = 2L,
                    year = today.year,
                    month = today.month,
                    budgetRials = 3_000_000L,
                ),
            ),
        )
        return DashboardViewModel(
            accountRepository = accounts,
            transactionRepository = transactions,
            budgetRepository = budgets,
            savingsGoalRepository = FakeSavingsGoalRepository(
                listOf(
                    SavingsGoal(
                        title = "سفر",
                        targetAmountRials = 10_000_000L,
                        currentAmountRials = 4_000_000L,
                    ),
                ),
            ),
            preferencesRepository = FakePreferencesRepository(),
            bucketEntryRepository = FakeBucketEntryRepository(bucketEntries),
            debtRepository = FakeDebtRepository(debts),
        )
    }

    @Test
    fun `debt summary reflects recorded debts`() = runTest {
        val dueSoon = JalaliDate.today().plusDays(3)
        val overdue = JalaliDate.today().plusDays(-2)
        val state = buildViewModel(
            debts = listOf(
                Debt(
                    id = 1L,
                    title = "وام",
                    kind = DebtKind.BANK,
                    accountId = 1L,
                    totalAmountRials = 10_000_000L,
                    paidAmountRials = 4_000_000L,
                    dueTimestamp = dueSoon.startOfDayMillis(),
                ),
                Debt(
                    id = 2L,
                    title = "قرض",
                    kind = DebtKind.PERSONAL,
                    totalAmountRials = 2_000_000L,
                    paidAmountRials = 500_000L,
                    dueTimestamp = overdue.startOfDayMillis(),
                ),
                Debt(
                    id = 3L,
                    title = "مستمر",
                    kind = DebtKind.PERSONAL,
                    totalAmountRials = 1_000_000L,
                    paidAmountRials = 1_000_000L,
                    isContinuous = true,
                ),
            ),
        ).uiState.first { !it.isLoading }

        assertEquals(3, state.debtSummary.debtCount)
        assertEquals(2, state.debtSummary.activeCount)
        assertEquals(1, state.debtSummary.overdueCount)
        assertEquals(13_000_000L, state.debtSummary.totalRials)
        assertEquals(5_500_000L, state.debtSummary.paidRials)
        assertEquals(7_500_000L, state.debtSummary.remainingRials)
    }

    @Test
    fun `every card selected sums balances and figures`() = runTest {
        val state = buildViewModel().uiState.first { !it.isLoading }

        assertNull(state.selectedAccountId)
        assertEquals(12_000_000L, state.balanceRials)
        assertEquals(1_000_000L, state.monthlyIncomeRials)
        assertEquals(2_000_000L, state.monthlyExpenseRials)
        assertEquals(2, state.recentTransactions.size)
        assertEquals("موجودی کل", state.balanceCaption)
    }

    @Test
    fun `selecting one card narrows balance, figures and rows`() = runTest {
        val viewModel = buildViewModel()
        viewModel.uiState.first { !it.isLoading }
        viewModel.selectAccount(2L)
        val state = viewModel.uiState.first { it.selectedAccountId == 2L }

        assertEquals(7_000_000L, state.balanceRials)
        assertEquals(0L, state.monthlyIncomeRials)
        assertEquals(2_000_000L, state.monthlyExpenseRials)
        assertTrue(state.recentTransactions.all { it.accountId == 2L })
        assertTrue(state.balanceCaption.contains("۳۴۸۹"))

        viewModel.selectAccount(null)
        val restored = viewModel.uiState.first { it.selectedAccountId == null }
        assertEquals(12_000_000L, restored.balanceRials)
        assertEquals(2, restored.recentTransactions.size)
    }

    @Test
    fun `budget summary is account based and follows the selected card`() = runTest {
        val viewModel = buildViewModel()
        val all = viewModel.uiState.first { !it.isLoading }

        assertEquals(3_000_000L, all.budgetSummary.totalBudgetRials)
        assertEquals(2_000_000L, all.budgetSummary.totalSpentRials)
        assertEquals(67, all.budgetSummary.usedPercent)
        assertEquals("حساب پس‌انداز", all.budgetSummary.rows.single().tag)

        viewModel.selectAccount(2L)
        val cardTwo = viewModel.uiState.first { it.selectedAccountId == 2L }
        assertEquals(3_000_000L, cardTwo.budgetSummary.totalBudgetRials)
        assertEquals(2_000_000L, cardTwo.budgetSummary.totalSpentRials)

        viewModel.selectAccount(1L)
        val cardOne = viewModel.uiState.first { it.selectedAccountId == 1L }
        assertEquals(0L, cardOne.budgetSummary.totalBudgetRials)
        assertEquals(0L, cardOne.budgetSummary.totalSpentRials)
        assertTrue(cardOne.budgetSummary.rows.isEmpty())
    }

    @Test
    fun `savings summary is exposed for the dashboard card`() = runTest {
        val state = buildViewModel().uiState.first { !it.isLoading }

        assertEquals(1, state.savingsSummary.goalCount)
        assertEquals(10_000_000L, state.savingsSummary.totalTargetRials)
        assertEquals(4_000_000L, state.savingsSummary.totalSavedRials)
        assertEquals(6_000_000L, state.savingsSummary.remainingRials)
        assertEquals(40, state.savingsSummary.progressPercent)
    }

    @Test
    fun `manual bucket entries feed the dashboard split with income percentages`() = runTest {
        val today = JalaliDate.today()
        val state = buildViewModel(
            bucketEntries = listOf(
                BucketEntry(
                    year = today.year,
                    month = today.month,
                    bucket = SpendingBucket.NEEDS,
                    amountRials = 400_000L,
                ),
                BucketEntry(
                    year = today.year,
                    month = today.month,
                    bucket = SpendingBucket.SAVINGS,
                    amountRials = 200_000L,
                ),
                // A previous month never leaks into this month's split.
                BucketEntry(
                    year = 1404,
                    month = 1,
                    bucket = SpendingBucket.WANTS,
                    amountRials = 900_000L,
                ),
            ),
        ).uiState.first { !it.isLoading }

        assertEquals(1_000_000L, state.monthlyIncomeRials)
        val needs = state.bucketSplits.single { it.bucket == SpendingBucket.NEEDS }
        assertEquals(400_000L, needs.recordedRials)
        assertEquals(500_000L, needs.recommendedRials)
        assertEquals(40, needs.percentOfIncome)
        assertEquals(0L, state.bucketSplits.single { it.bucket == SpendingBucket.WANTS }.recordedRials)
        assertEquals(200_000L, state.bucketSplits.single { it.bucket == SpendingBucket.SAVINGS }.recordedRials)
    }
}
