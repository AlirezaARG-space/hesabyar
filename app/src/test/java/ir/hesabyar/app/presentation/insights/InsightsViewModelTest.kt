package ir.hesabyar.app.presentation.insights

import ir.hesabyar.app.domain.analytics.AnalyticsCalculator
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeBucketEntryRepository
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

    private fun expense(
        amount: Long,
        timestamp: Long = today.startOfDayMillis(),
    ) = Transaction(
        accountId = 1L,
        type = TransactionType.EXPENSE,
        amountRials = amount,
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

    private fun entry(
        bucket: SpendingBucket,
        amountRials: Long,
        month: JalaliDate = currentMonth,
    ) = BucketEntry(
        year = month.year,
        month = month.month,
        bucket = bucket,
        amountRials = amountRials,
    )

    private suspend fun build(
        transactions: List<Transaction>,
        entries: List<BucketEntry> = emptyList(),
    ): Pair<InsightsViewModel, FakeBucketEntryRepository> {
        val transactionRepository = FakeTransactionRepository()
        transactions.forEach { transactionRepository.add(it) }
        val bucketRepository = FakeBucketEntryRepository(entries)
        val viewModel = InsightsViewModel(
            transactionRepository = transactionRepository,
            bucketEntryRepository = bucketRepository,
            preferencesRepository = FakePreferencesRepository(),
        )
        return viewModel to bucketRepository
    }

    @Test
    fun `income drives the suggestion and manual entries fill the buckets`() = runTest {
        val (viewModel, _) = build(
            transactions = listOf(
                income(10_000_000L),
                // An expense never changes the recorded side; categories are not involved.
                expense(9_000_000L),
            ),
            entries = listOf(
                entry(SpendingBucket.NEEDS, 2_000_000L),
                entry(SpendingBucket.WANTS, 1_000_000L),
                entry(SpendingBucket.SAVINGS, 500_000L),
            ),
        )
        val state = viewModel.uiState.first {
            !it.isLoading && it.insight.totalRecordedRials == 3_500_000L
        }

        assertEquals(currentMonth, state.selectedMonth)
        assertEquals(currentMonth.formatMonthYear(), state.monthLabel)
        assertEquals(10_000_000L, state.insight.incomeRials)
        assertEquals(5_000_000L, state.insight.splitFor(SpendingBucket.NEEDS).recommendedRials)
        assertEquals(3_000_000L, state.insight.splitFor(SpendingBucket.WANTS).recommendedRials)
        assertEquals(2_000_000L, state.insight.splitFor(SpendingBucket.SAVINGS).recommendedRials)
        assertEquals(2_000_000L, state.insight.splitFor(SpendingBucket.NEEDS).recordedRials)
        assertEquals(1_000_000L, state.insight.splitFor(SpendingBucket.WANTS).recordedRials)
        assertEquals(500_000L, state.insight.splitFor(SpendingBucket.SAVINGS).recordedRials)
        assertEquals(20, state.insight.splitFor(SpendingBucket.NEEDS).percentOfIncome)
        assertEquals(10, state.insight.splitFor(SpendingBucket.WANTS).percentOfIncome)
        assertEquals(5, state.insight.splitFor(SpendingBucket.SAVINGS).percentOfIncome)
    }

    @Test
    fun `adding an amount accumulates on the selected bucket and persists`() = runTest {
        val (viewModel, bucketRepository) = build(transactions = listOf(income(10_000_000L)))
        viewModel.uiState.first { !it.isLoading }

        viewModel.addToBucket(SpendingBucket.NEEDS, 2_000_000L)
        viewModel.addToBucket(SpendingBucket.NEEDS, 500_000L)
        viewModel.addToBucket(SpendingBucket.WANTS, 1_000_000L)

        val state = viewModel.uiState.first {
            !it.isLoading && it.insight.totalRecordedRials == 3_500_000L
        }
        assertEquals(2_500_000L, state.insight.splitFor(SpendingBucket.NEEDS).recordedRials)
        assertEquals(1_000_000L, state.insight.splitFor(SpendingBucket.WANTS).recordedRials)
        assertEquals(0L, state.insight.splitFor(SpendingBucket.SAVINGS).recordedRials)

        val stored = bucketRepository.entries()
        assertEquals(3, stored.size)
        assertEquals(2_500_000L, stored.filter { it.bucket == SpendingBucket.NEEDS }.sumOf { it.amountRials })
        assertEquals(currentMonth.year, stored.first().year)
        assertEquals(currentMonth.month, stored.first().month)
    }

    @Test
    fun `the insight always starts at the running month and ignores earlier months`() = runTest {
        val (viewModel, _) = build(
            transactions = emptyList(),
            entries = listOf(
                entry(SpendingBucket.NEEDS, 700_000L, month = previousMonth),
                entry(SpendingBucket.NEEDS, 200_000L, month = currentMonth),
            ),
        )

        val state = viewModel.uiState.first {
            it.selectedMonth == currentMonth && !it.isLoading
        }

        // There is intentionally no navigation into past months any more.
        assertEquals(currentMonth, state.selectedMonth)
        assertEquals(200_000L, state.insight.totalRecordedRials)
        assertEquals(200_000L, state.insight.splitFor(SpendingBucket.NEEDS).recordedRials)
    }

    @Test
    fun `each recorded amount is listed and can be deleted`() = runTest {
        val (viewModel, bucketRepository) = build(transactions = listOf(income(10_000_000L)))
        viewModel.uiState.first { !it.isLoading }

        viewModel.addToBucket(SpendingBucket.NEEDS, 2_000_000L)
        viewModel.addToBucket(SpendingBucket.NEEDS, 500_000L)

        val withEntries = viewModel.uiState.first {
            !it.isLoading && it.insight.totalRecordedRials == 2_500_000L
        }
        val needsEntries = withEntries.entriesByBucket.getValue(SpendingBucket.NEEDS)
        assertEquals(listOf(2_000_000L, 500_000L), needsEntries.map { it.amountRials })

        // Deleting a single wrong entry leaves the other one intact.
        viewModel.removeEntry(needsEntries.first().id)

        val afterDelete = viewModel.uiState.first {
            !it.isLoading && it.insight.totalRecordedRials == 500_000L
        }
        assertEquals(500_000L, afterDelete.insight.splitFor(SpendingBucket.NEEDS).recordedRials)
        assertEquals(listOf(500_000L), bucketRepository.entries().map { it.amountRials })
    }

    @Test
    fun `deleting a missing id changes nothing`() = runTest {
        val (viewModel, bucketRepository) = build(transactions = listOf(income(1_000_000L)))
        viewModel.uiState.first { !it.isLoading }
        viewModel.addToBucket(SpendingBucket.WANTS, 100_000L)
        viewModel.uiState.first { !it.isLoading && it.insight.totalRecordedRials == 100_000L }

        viewModel.removeEntry(0L)
        viewModel.removeEntry(9_999L)

        assertEquals(1, bucketRepository.entries().size)
        assertEquals(100_000L, viewModel.uiState.first().insight.totalRecordedRials)
    }

    @Test
    fun `zero income has no recommendations but still shows manual amounts`() = runTest {
        val (viewModel, _) = build(
            transactions = emptyList(),
            entries = listOf(entry(SpendingBucket.NEEDS, 900_000L)),
        )
        val state = viewModel.uiState.first {
            !it.isLoading && it.insight.totalRecordedRials == 900_000L
        }

        assertFalse(state.insight.hasIncome)
        assertEquals(0L, state.insight.incomeRials)
        assertNull(state.insight.splitFor(SpendingBucket.NEEDS).percentOfIncome)
        assertEquals(0L, state.insight.splitFor(SpendingBucket.NEEDS).recommendedRials)
        assertEquals(900_000L, state.insight.splitFor(SpendingBucket.NEEDS).recordedRials)
    }

    @Test
    fun `non-positive additions are ignored`() = runTest {
        val (viewModel, bucketRepository) = build(transactions = listOf(income(1_000_000L)))
        viewModel.uiState.first { !it.isLoading }

        viewModel.addToBucket(SpendingBucket.NEEDS, 0L)
        viewModel.addToBucket(SpendingBucket.NEEDS, -50_000L)

        val state = viewModel.uiState.first { !it.isLoading }
        assertEquals(0L, state.insight.totalRecordedRials)
        assertTrue(bucketRepository.entries().isEmpty())
    }
}
