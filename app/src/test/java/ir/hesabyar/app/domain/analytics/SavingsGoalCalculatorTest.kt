package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavingsGoalCalculatorTest {

    private val today = JalaliDate(1405, 9, 20)

    private fun goal(
        title: String = "سفر",
        target: Long = 10_000_000L,
        current: Long = 4_000_000L,
        deadline: JalaliDate? = null,
    ) = SavingsGoal(
        title = title,
        targetAmountRials = target,
        currentAmountRials = current,
        deadlineTimestamp = deadline?.let { JalaliCalendar.toEpochMillis(it) },
    )

    @Test
    fun `status reports remaining and percent`() {
        val status = SavingsGoalCalculator.status(goal(), today)

        assertEquals(6_000_000L, status.remainingRials)
        assertEquals(40, status.progressPercent)
        assertFalse(status.isComplete)
        assertNull(status.daysLeft)
        assertNull(status.weeklySuggestionRials)
    }

    @Test
    fun `over-filled goal is complete and never negative`() {
        val status = SavingsGoalCalculator.status(
            goal(target = 5_000_000L, current = 7_500_000L),
            today,
        )

        assertEquals(0L, status.remainingRials)
        assertEquals(150, status.progressPercent)
        assertTrue(status.isComplete)
        assertFalse(status.isOverdue)
    }

    @Test
    fun `days left is counted in Jalali dates`() {
        val status = SavingsGoalCalculator.status(
            goal(deadline = JalaliDate(1405, 10, 5)),
            today,
        )

        assertEquals(15L, status.daysLeft)
        assertFalse(status.isOverdue)
    }

    @Test
    fun `past deadline is overdue when not complete`() {
        val overdue = SavingsGoalCalculator.status(
            goal(deadline = JalaliDate(1405, 9, 19)),
            today,
        )
        assertTrue(overdue.isOverdue)
        assertNull(overdue.weeklySuggestionRials)

        val done = SavingsGoalCalculator.status(
            goal(target = 1_000_000L, current = 1_000_000L, deadline = JalaliDate(1405, 9, 19)),
            today,
        )
        assertFalse(done.isOverdue)
    }

    @Test
    fun `weekly suggestion rounds the remaining amount up over whole weeks`() {
        assertEquals(50_000L, SavingsGoalCalculator.weeklySuggestion(100_000L, 14L))
        assertEquals(50_000L, SavingsGoalCalculator.weeklySuggestion(100_000L, 8L))
        assertEquals(100_000L, SavingsGoalCalculator.weeklySuggestion(100_000L, 7L))
        assertEquals(100_000L, SavingsGoalCalculator.weeklySuggestion(100_000L, 1L))
        // 100_001 over three weeks rounds up so the user is never short.
        assertEquals(33_334L, SavingsGoalCalculator.weeklySuggestion(100_001L, 21L))
        assertNull(SavingsGoalCalculator.weeklySuggestion(100_000L, 0L))
        assertNull(SavingsGoalCalculator.weeklySuggestion(100_000L, -3L))
        assertNull(SavingsGoalCalculator.weeklySuggestion(0L, 14L))
        assertNull(SavingsGoalCalculator.weeklySuggestion(100_000L, null))
    }

    @Test
    fun `deadline produces a weekly suggestion`() {
        val status = SavingsGoalCalculator.status(
            goal(target = 10_000_000L, current = 4_000_000L, deadline = JalaliDate(1405, 10, 5)),
            today,
        )

        // 6,000,000 over 15 days = 3 whole weeks (ceil) -> 2,000,000 per week.
        assertEquals(2_000_000L, status.weeklySuggestionRials)
    }

    @Test
    fun `summary adds targets and savings and clamps progress`() {
        val summary = SavingsGoalCalculator.summarize(
            listOf(
                goal(target = 10_000_000L, current = 4_000_000L),
                goal(target = 6_000_000L, current = 9_000_000L),
            ),
        )

        assertEquals(2, summary.goalCount)
        assertTrue(summary.hasGoals)
        assertEquals(16_000_000L, summary.totalTargetRials)
        assertEquals(13_000_000L, summary.totalSavedRials)
        assertEquals(3_000_000L, summary.remainingRials)
        assertEquals(0.8125f, summary.progressFraction, 0.0001f)
        assertEquals(81, summary.progressPercent)
    }

    @Test
    fun `empty summary is safe`() {
        val summary = SavingsGoalCalculator.summarize(emptyList())

        assertFalse(summary.hasGoals)
        assertEquals(0L, summary.remainingRials)
        assertEquals(0, summary.progressPercent)
        assertEquals(0f, summary.progressFraction)
    }
}
