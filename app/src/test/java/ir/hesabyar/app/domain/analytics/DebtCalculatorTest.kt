package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtCalculatorTest {

    private val today = JalaliDate(1405, 9, 24)

    private fun dated(
        id: Long = 1L,
        total: Long = 10_000_000L,
        paid: Long = 2_000_000L,
        due: JalaliDate = JalaliDate(1405, 10, 10),
    ) = Debt(
        id = id,
        title = "وام",
        kind = DebtKind.BANK,
        totalAmountRials = total,
        paidAmountRials = paid,
        isContinuous = false,
        dueTimestamp = due.startOfDayMillis(),
    )

    private fun continuous(
        id: Long = 2L,
        total: Long = 5_000_000L,
        paid: Long = 1_000_000L,
    ) = Debt(
        id = id,
        title = "قرض",
        kind = DebtKind.PERSONAL,
        totalAmountRials = total,
        paidAmountRials = paid,
        isContinuous = true,
        dueTimestamp = null,
    )

    @Test
    fun `remaining and percent are derived from total and paid`() {
        val status = DebtCalculator.status(dated(), today)

        assertEquals(8_000_000L, status.remainingRials)
        assertEquals(20, status.paidPercent)
        assertEquals(0.2f, status.progressFraction, 0.0001f)
        assertEquals(16L, status.daysLeft)
        assertFalse(status.isSettled)
        assertFalse(status.isOverdue)
        assertFalse(status.isDueToday)
    }

    @Test
    fun `due today is not overdue and a past date is overdue`() {
        val dueToday = DebtCalculator.status(dated(due = today), today)
        assertEquals(0L, dueToday.daysLeft)
        assertTrue(dueToday.isDueToday)
        assertFalse(dueToday.isOverdue)

        val past = DebtCalculator.status(dated(due = JalaliDate(1405, 9, 20)), today)
        assertEquals(-4L, past.daysLeft)
        assertTrue(past.isOverdue)
        assertFalse(past.isDueToday)
    }

    @Test
    fun `a settled debt is never overdue even with a past due date`() {
        val settled = DebtCalculator.status(
            dated(total = 10_000_000L, paid = 10_000_000L, due = JalaliDate(1405, 9, 1)),
            today,
        )

        assertTrue(settled.isSettled)
        assertEquals(0L, settled.remainingRials)
        assertEquals(100, settled.paidPercent)
        assertFalse(settled.isOverdue)
        assertFalse(settled.isDueToday)
    }

    @Test
    fun `continuous debt has no days left and is never overdue`() {
        val status = DebtCalculator.status(continuous(), today)

        assertNull(status.daysLeft)
        assertFalse(status.isOverdue)
        assertFalse(status.isDueToday)
        assertEquals(4_000_000L, status.remainingRials)
        assertEquals(20, status.paidPercent)
    }

    @Test
    fun `overpaid or out-of-range values are clamped in derived numbers`() {
        val status = DebtCalculator.status(
            dated(total = 1_000_000L, paid = 1_500_000L),
            today,
        )

        assertTrue(status.isSettled)
        assertEquals(0L, status.remainingRials)
        assertEquals(100, status.paidPercent)
        assertEquals(1f, status.progressFraction, 0.0001f)
    }

    @Test
    fun `summary totals active, paid, remaining and overdue counts`() {
        val settled = dated(id = 3L, total = 4_000_000L, paid = 4_000_000L)
        val overdue = dated(
            id = 4L,
            total = 8_000_000L,
            paid = 1_000_000L,
            due = JalaliDate(1405, 9, 10),
        )
        val summary = DebtCalculator.summarize(
            listOf(dated(), continuous(), settled, overdue),
            today,
        )

        assertEquals(4, summary.debtCount)
        assertEquals(3, summary.activeCount)
        assertEquals(1, summary.overdueCount)
        assertEquals(27_000_000L, summary.totalRials)
        assertEquals(8_000_000L, summary.paidRials)
        assertEquals(19_000_000L, summary.remainingRials)
        assertEquals(30, summary.paidPercent)
        assertEquals(8f / 27f, summary.progressFraction, 0.0001f)
    }

    @Test
    fun `empty list summarizes to zero`() {
        val summary = DebtCalculator.summarize(emptyList(), today)

        assertFalse(summary.hasDebts)
        assertEquals(0, summary.debtCount)
        assertEquals(0L, summary.remainingRials)
        assertEquals(0f, summary.progressFraction, 0.0001f)
    }
}
