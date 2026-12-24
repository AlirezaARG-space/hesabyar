package ir.hesabyar.app.data.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionAlertNotifierTest {

    @Test
    fun `the transaction alert asks the requested question and points to category selection`() {
        assertEquals("می‌خوای بنویسی برای چی بوده؟", TransactionAlertNotifier.MESSAGE)
        assertTrue(TransactionAlertNotifier.TITLE.isNotBlank())
        assertTrue(TransactionAlertNotifier.HINT.contains("دسته‌بندی"))
    }

    @Test
    fun `transaction alert channel id is distinct from the reminder channels`() {
        assertEquals("transaction_alerts", TransactionAlertNotifier.CHANNEL_ID)
        assertTrue(TransactionAlertNotifier.CHANNEL_ID != BudgetReminderNotifier.CHANNEL_ID)
        assertTrue(TransactionAlertNotifier.CHANNEL_ID != BudgetThresholdNotifier.CHANNEL_ID)
        assertTrue(TransactionAlertNotifier.CHANNEL_ID != DebtReminderNotifier.CHANNEL_ID)
    }
}
