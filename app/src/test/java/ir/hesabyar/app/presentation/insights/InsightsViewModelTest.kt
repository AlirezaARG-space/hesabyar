package ir.hesabyar.app.presentation.insights

import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeCategoryRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import ir.hesabyar.app.util.JalaliCalendar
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModelTest {

    private val today = JalaliDate.today()
    private val currentMonth = today.startOfMonth()
    private val previousMonth = AnalyticsCalculator.shiftMonth(currentMonth, -1).startOfMonth()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun category(
        id: Long,
        name: String,
        bucket: SpendingBucket?,
    ) = Category(
        id = id,
        name = name,
        iconName = "restaurant",
        type = TransactionType.EXPENSE,
        spendingBucket = bucket,
    )

    private fun expense(
        amount: Long,
        categoryId: Long? = null,
        timestamp: Long = today.startOfDayMillis(),
    ) = Transaction(
        accountId = 1L,
        type = TransactionType.EXPENSE,
        amountRials = amount,
        categoryId = categoryId,
        timestamp = timestamp,
    )

    private fun income(
        amount: Long,
        timestamp: Long = today.startOfDayMillis(),
    ) = Transaction(
        accountId = 1L,
        type = TransactionType.INCOME,
        amountRials = amount,
        timestamp = timestamp,
    )

    private suspend fun build(
        categories: List<Category>,
        transactions: List<Transaction>,
    ): Pair<InsightsViewModel, FakeCategoryRepository> {
        val categoryRepository = FakeCategoryRepository(categories)
        val transactionRepository = FakeTransactionRepository()
        transactions.forEach { transactionRepository.add(it) }
        val viewModel = InsightsViewModel(
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            preferencesRepository = FakePreferencesRepository(),
        )
        return viewModel to categoryRepository
    }

    @Test
    fun `current month splits categorized spending and counts uncategorized`() = runTest {
        val (viewModel, _) = build(
            categories = listOf(
                category(1L, "خوراک", SpendingBucket.NEEDS),
                category(2L, "خرید", SpendingBucket.WANTS),
                category(3L, "سایر", null),
            ),
            transactions = listOf(
                income(10_000_000L),
                expense(2_000_000L, categoryId = 1L),
                expense(1_000_000L, categoryId = 2L),
                expense(3_000_000L, categoryId = null),
                expense(500_000L, categoryId = 3L),
            ),
        )
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(currentMonth, state.selectedMonth)
        assertEquals(currentMonth.formatMonthYear(), state.monthLabel)
        assertFalse(state.canGoNextMonth)
        assertEquals(10_000_000L, state.insight.incomeRials)
        assertEquals(2_000_000L, state.insight.splitFor(SpendingBucket.NEEDS).actualRials)
        assertEquals(1_000_000L, state.insight.splitFor(SpendingBucket.WANTS).actualRials)
        assertEquals(0L, state.insight.splitFor(SpendingBucket.SAVINGS).actualRials)
        assertEquals(3_500_000L, state.insight.unassignedExpenseRials)
        assertEquals(2, state.insight.unassignedCount)
        assertEquals(6_500_000L, state.insight.totalExpenseRials)
        assertEquals(3, state.categoryRows.size)
        // Unmapped categories are listed first so the user notices them.
        assertEquals(3L, state.categoryRows.first().categoryId)
        assertEquals(500_000L, state.categoryRows.first().spentRials)
    }

    @Test
    fun `changing the mapping re-splits the month and persists`() = runTest {
        val (viewModel, categoryRepository) = build(
            categories = listOf(category(1L, "خوراک", SpendingBucket.NEEDS)),
            transactions = listOf(
                income(10_000_000L),
                expense(2_000_000L, categoryId = 1L),
            ),
        )
        viewModel.uiState.first { !it.isLoading }

        viewModel.setBucket(1L, SpendingBucket.SAVINGS)

        val state = viewModel.uiState.first {
            it.insight.splitFor(SpendingBucket.SAVINGS).actualRials == 2_000_000L
        }
        assertEquals(0L, state.insight.splitFor(SpendingBucket.NEEDS).actualRials)
        assertEquals(SpendingBucket.SAVINGS, state.categoryRows.single().bucket)
        assertEquals(
            SpendingBucket.SAVINGS,
            categoryRepository.observeAll().first().single().spendingBucket,
        )
    }

    @Test
    fun `month navigation covers the past but never the future`() = runTest {
        val (viewModel, _) = build(
            categories = listOf(category(1L, "خوراک", SpendingBucket.NEEDS)),
            transactions = listOf(
                expense(700_000L, categoryId = 1L, timestamp = JalaliCalendar.monthRange(previousMonth).first),
                expense(200_000L, categoryId = 1L),
            ),
        )
        viewModel.uiState.first { !it.isLoading }

        viewModel.previousMonth()
        val previous = viewModel.uiState.first { it.selectedMonth == previousMonth }
        assertEquals(700_000L, previous.insight.splitFor(SpendingBucket.NEEDS).actualRials)
        assertTrue(previous.canGoNextMonth)

        viewModel.nextMonth()
        val back = viewModel.uiState.first { it.selectedMonth == currentMonth }
        assertFalse(back.canGoNextMonth)

        // A second "next" must not move past the running month.
        viewModel.nextMonth()
        assertEquals(currentMonth, viewModel.uiState.first().selectedMonth)
    }

    @Test
    fun `zero income has no recommendations but still reconciles expenses`() = runTest {
        val (viewModel, _) = build(
            categories = listOf(category(1L, "خوراک", SpendingBucket.NEEDS)),
            transactions = listOf(expense(900_000L, categoryId = 1L)),
        )
        val state = viewModel.uiState.first { !it.isLoading }

        assertFalse(state.insight.hasIncome)
        assertEquals(0L, state.insight.incomeRials)
        assertNull(state.insight.splitFor(SpendingBucket.NEEDS).percentOfIncome)
        assertEquals(0L, state.insight.splitFor(SpendingBucket.NEEDS).recommendedRials)
        assertEquals(900_000L, state.insight.totalExpenseRials)
    }
}
