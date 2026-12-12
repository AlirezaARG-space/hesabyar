package ir.hesabyar.app.presentation.savings

import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeSavingsGoalRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class SavingsGoalsViewModelTest {

    private val today = JalaliDate.today()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun goal(
        id: Long = 1L,
        title: String = "سفر",
        target: Long = 10_000_000L,
        current: Long = 4_000_000L,
        deadline: JalaliDate? = null,
    ) = SavingsGoal(
        id = id,
        title = title,
        targetAmountRials = target,
        currentAmountRials = current,
        deadlineTimestamp = deadline?.startOfDayMillis(),
    )

    private fun build(
        goals: List<SavingsGoal> = emptyList(),
        preferences: FakePreferencesRepository = FakePreferencesRepository(),
    ): Pair<SavingsGoalsViewModel, FakeSavingsGoalRepository> {
        val repository = FakeSavingsGoalRepository(goals)
        val viewModel = SavingsGoalsViewModel(
            savingsGoalRepository = repository,
            preferencesRepository = preferences,
        )
        return viewModel to repository
    }

    @Test
    fun `empty state has no goals`() = runTest {
        val (viewModel, _) = build()
        val state = viewModel.uiState.first { !it.isLoading }

        assertTrue(state.goals.isEmpty())
        assertTrue(!state.summary.hasGoals)
        assertEquals(0L, state.summary.remainingRials)
    }

    @Test
    fun `rows carry progress, remaining and weekly suggestion`() = runTest {
        val deadline = today.plusDays(14)
        val (viewModel, _) = build(listOf(goal(deadline = deadline)))
        val state = viewModel.uiState.first { !it.isLoading }

        val row = state.goals.single()
        assertEquals("سفر", row.title)
        assertEquals(6_000_000L, row.remainingRials)
        assertEquals(40, row.progressPercent)
        assertEquals(deadline, row.deadline)
        assertEquals(14L, row.daysLeft)
        assertEquals(3_000_000L, row.weeklySuggestionRials)
        assertEquals(1, state.summary.goalCount)
        assertEquals(10_000_000L, state.summary.totalTargetRials)
        assertEquals(4_000_000L, state.summary.totalSavedRials)
    }

    @Test
    fun `creating a goal persists it and computes the next id`() = runTest {
        val (viewModel, repository) = build()
        viewModel.uiState.first { !it.isLoading }

        viewModel.saveGoal(
            id = 0L,
            title = "  خرید لپ‌تاپ  ",
            targetRials = 50_000_000L,
            currentRials = 10_000_000L,
            deadline = null,
        )
        advanceUntilIdle()

        val stored = repository.observeAll().first().single()
        assertEquals("خرید لپ‌تاپ", stored.title)
        assertEquals(50_000_000L, stored.targetAmountRials)
        assertEquals(10_000_000L, stored.currentAmountRials)
        assertNull(stored.deadlineTimestamp)

        val state = viewModel.uiState.first { it.goals.isNotEmpty() }
        assertEquals(1, state.goals.single().id)
        assertNull(state.goals.single().weeklySuggestionRials)
    }

    @Test
    fun `editing keeps the id and updates values`() = runTest {
        val (viewModel, repository) = build(listOf(goal(id = 7L)))
        viewModel.uiState.first { !it.isLoading }

        viewModel.saveGoal(
            id = 7L,
            title = "سفر شمال",
            targetRials = 20_000_000L,
            currentRials = 5_000_000L,
            deadline = today.plusDays(21),
        )
        advanceUntilIdle()

        val stored = repository.observeAll().first().single()
        assertEquals(7L, stored.id)
        assertEquals("سفر شمال", stored.title)
        assertEquals(20_000_000L, stored.targetAmountRials)
        assertEquals(5_000_000L, stored.currentAmountRials)
        assertEquals(today.plusDays(21).startOfDayMillis(), stored.deadlineTimestamp)
    }

    @Test
    fun `deleting removes only the target goal`() = runTest {
        val (viewModel, repository) = build(
            listOf(goal(id = 1L, title = "اول"), goal(id = 2L, title = "دوم")),
        )
        viewModel.uiState.first { !it.isLoading }

        viewModel.deleteGoal(1L)
        advanceUntilIdle()

        val remaining = repository.observeAll().first()
        assertEquals(1, remaining.size)
        assertEquals(2L, remaining.single().id)
    }

    @Test
    fun `contributions add on top of the collected amount`() = runTest {
        val (viewModel, repository) = build(
            listOf(goal(id = 1L, target = 100_000_000L, current = 4_000_000L)),
        )
        viewModel.uiState.first { !it.isLoading }

        // Quick preset 100,000 Toman then the 1,000,000 Toman preset, both stored in Rials.
        viewModel.addContribution(1L, 1_000_000L)
        advanceUntilIdle()
        viewModel.addContribution(1L, 10_000_000L)
        advanceUntilIdle()

        val stored = repository.observeAll().first().single()
        assertEquals(15_000_000L, stored.currentAmountRials)
        assertEquals(100_000_000L, stored.targetAmountRials)

        val row = viewModel.uiState.first { it.goals.single().currentRials == 15_000_000L }.goals.single()
        assertEquals(15_000_000L, row.currentRials)
        assertEquals(85_000_000L, row.remainingRials)
        assertEquals(15, row.progressPercent)
    }

    @Test
    fun `contributions keep accumulating past the target`() = runTest {
        val (viewModel, repository) = build(
            listOf(goal(id = 1L, target = 1_000_000L, current = 900_000L)),
        )
        viewModel.uiState.first { !it.isLoading }

        viewModel.addContribution(1L, 500_000L)
        advanceUntilIdle()

        val stored = repository.observeAll().first().single()
        assertEquals(1_400_000L, stored.currentAmountRials)

        val row = viewModel.uiState.first { it.goals.single().currentRials == 1_400_000L }.goals.single()
        assertTrue(row.isComplete)
        assertEquals(0L, row.remainingRials)
        assertEquals(140, row.progressPercent)
    }

    @Test
    fun `non-positive contributions are rejected`() = runTest {
        val (viewModel, repository) = build(listOf(goal(id = 1L, current = 4_000_000L)))
        viewModel.uiState.first { !it.isLoading }

        viewModel.addContribution(1L, 0L)
        viewModel.addContribution(1L, -1_000L)
        advanceUntilIdle()

        assertEquals(4_000_000L, repository.observeAll().first().single().currentAmountRials)
    }

    @Test
    fun `invalid input is rejected before touching the repository`() = runTest {
        val (viewModel, repository) = build()
        viewModel.uiState.first { !it.isLoading }

        viewModel.saveGoal(0L, "   ", 10_000_000L, 0L, null)
        viewModel.saveGoal(0L, "هدف", 0L, 0L, null)
        viewModel.saveGoal(0L, "هدف", 10_000_000L, -1L, null)
        advanceUntilIdle()

        assertTrue(repository.observeAll().first().isEmpty())
    }

    @Test
    fun `quick chip labels follow the amount unit`() {
        // Presets are stored in Rials: 100,000 and 1,000,000 Toman.
        assertEquals("+۱۰۰,۰۰۰", quickChipLabel(1_000_000L, AmountUnit.TOMAN))
        assertEquals("+۱,۰۰۰,۰۰۰", quickChipLabel(10_000_000L, AmountUnit.TOMAN))
        assertEquals("+۱,۰۰۰,۰۰۰", quickChipLabel(1_000_000L, AmountUnit.RIAL))
        assertEquals("+۱۰,۰۰۰,۰۰۰", quickChipLabel(10_000_000L, AmountUnit.RIAL))
    }

    @Test
    fun `privacy and amount unit flow into the state`() = runTest {
        val preferences = FakePreferencesRepository().apply {
            setPrivacyMode(true)
        }
        val (viewModel, _) = build(listOf(goal()), preferences)
        val state = viewModel.uiState.first { !it.isLoading && it.privacyMode }

        assertTrue(state.privacyMode)
        assertEquals(preferences.amountUnit.value, state.amountUnit)
    }

    @Test
    fun `past deadline is flagged overdue`() = runTest {
        val (viewModel, _) = build(
            listOf(goal(current = 2_000_000L, deadline = today.plusDays(-2))),
        )
        val state = viewModel.uiState.first { !it.isLoading }

        assertTrue(state.goals.single().isOverdue)
        assertEquals(-2L, state.goals.single().daysLeft)
        assertNull(state.goals.single().weeklySuggestionRials)
    }

    @Test
    fun `saving a goal with a past deadline is rejected`() = runTest {
        val (viewModel, repository) = build()
        viewModel.uiState.first { !it.isLoading }

        viewModel.saveGoal(
            id = 0L,
            title = "هدف قدیمی",
            targetRials = 10_000_000L,
            currentRials = 0L,
            deadline = today.plusDays(-1),
        )
        viewModel.saveGoal(
            id = 0L,
            title = "هدف امروز",
            targetRials = 10_000_000L,
            currentRials = 0L,
            deadline = today,
        )
        advanceUntilIdle()

        // Only today's deadline is accepted; yesterday never reaches the repository.
        val stored = repository.observeAll().first().single()
        assertEquals("هدف امروز", stored.title)
        assertEquals(today.startOfDayMillis(), stored.deadlineTimestamp)
    }

    @Test
    fun `deadline round-trips through the epoch timestamp`() = runTest {
        val deadline = JalaliDate(1405, 12, 29)
        val (viewModel, _) = build(
            listOf(
                SavingsGoal(
                    id = 3L,
                    title = "نوروز",
                    targetAmountRials = 5_000_000L,
                    deadlineTimestamp = JalaliCalendar.toEpochMillis(deadline),
                ),
            ),
        )
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(deadline, state.goals.single().deadline)
    }
}
