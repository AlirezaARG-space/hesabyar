package ir.hesabyar.app.domain.reminder

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtReminderPlannerTest {

    private val today = JalaliDate(1405, 9, 25)

    private fun debt(
        id: Long = 1L,
        title: String = "وام مسکن",
        total: Long = 10_000_000L,
        paid: Long = 2_000_000L,
        due: JalaliDate? = today.plusDays(2),
        isContinuous: Boolean = false,
    ) = Debt(
        id = id,
        title = title,
        kind = DebtKind.BANK,
        totalAmountRials = total,
        paidAmountRials = paid,
        isContinuous = isContinuous,
        dueTimestamp = if (isContinuous || due == null) null else due.startOfDayMillis(),
    )

    private fun evaluate(
        debts: List<Debt>,
        notified: Set<String> = emptySet(),
    ) = DebtReminderPlanner.evaluate(debts = debts, today = today, notifiedKeys = notified)

    @Test
    fun `active due-dated debts in the window alert with their days left and key`() {
        val due = today.plusDays(2)
        val result = evaluate(listOf(debt(id = 7L, title = "وام مسکن", due = due)))

        val alert = result.alerts.single()
        assertEquals(7L, alert.debtId)
        assertEquals("وام مسکن", alert.title)
        assertEquals(due, alert.dueDate)
        assertEquals(2L, alert.daysLeft)
        assertEquals("7:${due.startOfDayMillis()}", alert.key)
        assertEquals(setOf(alert.key), result.keysToMark)
    }

    @Test
    fun `the window runs from three days before through the due day itself`() {
        val debts = listOf(
            debt(id = 1L, due = today.plusDays(3)),
            debt(id = 2L, due = today.plusDays(4)),
            debt(id = 3L, due = today),
            debt(id = 4L, due = today.plusDays(1)),
            debt(id = 5L, due = today.plusDays(-1)),
        )
        val result = evaluate(debts)

        assertEquals(listOf(3L, 4L, 1L), result.alerts.map { it.debtId })
        assertEquals(listOf(0L, 1L, 3L), result.alerts.map { it.daysLeft })
        assertEquals(3, result.keysToMark.size)
        assertEquals(today.plusDays(3), result.alerts.last().dueDate)
    }

    @Test
    fun `continuous and settled debts never alert`() {
        val result = evaluate(
            listOf(
                debt(id = 1L, isContinuous = true, due = null),
                debt(id = 2L, total = 5_000_000L, paid = 5_000_000L, due = today),
                debt(id = 3L, title = "تسویه‌شدهٔ قدیمی", total = 1_000_000L, paid = 1_000_000L, due = today.plusDays(-10)),
            ),
        )

        assertTrue(result.alerts.isEmpty())
        assertTrue(result.keysToMark.isEmpty())
    }

    @Test
    fun `an already notified debt is not repeated`() {
        val d = debt(id = 1L, due = today)
        val key = DebtReminderPlanner.key(1L, d.dueTimestamp!!)

        val first = evaluate(listOf(d))
        assertEquals(1, first.alerts.size)
        val second = evaluate(listOf(d), notified = setOf(key))

        assertTrue(second.alerts.isEmpty())
        assertTrue(second.keysToMark.isEmpty())
    }

    @Test
    fun `changing the due date creates a new key and alerts again`() {
        val original = debt(id = 1L, due = today.plusDays(1))
        val oldKey = DebtReminderPlanner.key(1L, original.dueTimestamp!!)
        val moved = original.copy(dueTimestamp = today.plusDays(3).startOfDayMillis())
        val newKey = DebtReminderPlanner.key(1L, moved.dueTimestamp!!)

        val result = evaluate(listOf(moved), notified = setOf(oldKey))

        assertFalse(oldKey == newKey)
        assertEquals(3L, result.alerts.single().daysLeft)
        assertEquals(setOf(newKey), result.keysToMark)
        assertTrue(result.keysToMark.none { it == oldKey })
    }

    @Test
    fun `multiple debts are ordered by days left then id`() {
        val result = evaluate(
            listOf(
                debt(id = 5L, title = "پنج", due = today.plusDays(2)),
                debt(id = 2L, title = "دو", due = today.plusDays(2)),
                debt(id = 9L, title = "نه", due = today),
            ),
        )

        assertEquals(listOf(9L, 2L, 5L), result.alerts.map { it.debtId })
        assertEquals(listOf("نه", "دو", "پنج"), result.alerts.map { it.title })
        // Keys are remembered only for debts in the reminder window (outside-window debts stay quiet).
        assertEquals(3, result.keysToMark.size)
    }
}
