package ir.hesabyar.app.domain.reminder

import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetReminderPlannerTest {

    // Azar 1405 has 30 days; the reminder window is 28..30.
    private val windowDay = JalaliDate(1405, 9, 28)
    private val beforeWindow = JalaliDate(1405, 9, 27)
    private val lastDay = JalaliDate(1405, 9, 30)

    @Test
    fun `reminder window covers the final three days`() {
        assertTrue(BudgetReminderPlanner.isReminderWindow(windowDay))
        assertTrue(BudgetReminderPlanner.isReminderWindow(lastDay))
        assertFalse(BudgetReminderPlanner.isReminderWindow(beforeWindow))
        assertFalse(BudgetReminderPlanner.isReminderWindow(JalaliDate(1405, 9, 1)))
    }

    @Test
    fun `next month rolls over at the end of the year`() {
        assertEquals(
            JalaliDate(1405, 10, 1),
            BudgetReminderPlanner.nextMonth(windowDay),
        )
        assertEquals(
            JalaliDate(1406, 1, 1),
            BudgetReminderPlanner.nextMonth(JalaliDate(1405, 12, 29)),
        )
        assertEquals("1405-10", BudgetReminderPlanner.monthKey(JalaliDate(1405, 10, 1)))
    }

    @Test
    fun `notifies once in the window when next month has no budget`() {
        val decision = BudgetReminderPlanner.decide(
            today = windowDay,
            hasActiveAccounts = true,
            nextMonthHasBudget = false,
            lastNotifiedMonthKey = null,
        )

        assertTrue(decision.shouldNotify)
        assertEquals(JalaliDate(1405, 10, 1), decision.nextMonth)
        assertEquals("1405-10", decision.nextMonthKey)
    }

    @Test
    fun `does not notify after next month is planned`() {
        val decision = BudgetReminderPlanner.decide(
            today = windowDay,
            hasActiveAccounts = true,
            nextMonthHasBudget = true,
            lastNotifiedMonthKey = null,
        )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun `does not notify twice for the same upcoming month`() {
        val decision = BudgetReminderPlanner.decide(
            today = lastDay,
            hasActiveAccounts = true,
            nextMonthHasBudget = false,
            lastNotifiedMonthKey = "1405-10",
        )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun `does not notify outside the window or without accounts`() {
        assertFalse(
            BudgetReminderPlanner.decide(
                today = beforeWindow,
                hasActiveAccounts = true,
                nextMonthHasBudget = false,
                lastNotifiedMonthKey = null,
            ).shouldNotify,
        )
        assertFalse(
            BudgetReminderPlanner.decide(
                today = windowDay,
                hasActiveAccounts = false,
                nextMonthHasBudget = false,
                lastNotifiedMonthKey = null,
            ).shouldNotify,
        )
    }
}
