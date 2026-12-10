package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsSyncSummaryTextTest {

    @Test
    fun `resync with only duplicates does not claim nothing was recorded`() {
        val text = SmsSyncSummary(
            scanned = 6_100,
            inserted = 0,
            duplicates = 6_099,
            ignored = 1,
            oldestScannedAt = 1_500_000_000_000L,
        ).toPersianSummary()

        assertFalse(text.contains("هیچ تراکنشی از این پیامک‌ها ثبت نشد"))
        assertFalse(text.contains("قدیمی‌ترین تراکنش ثبت‌شده"))
        assertTrue(text.contains("تکراری: ۶۰۹۹"))
    }

    @Test
    fun `first sync with no matches reports that nothing was recorded`() {
        val text = SmsSyncSummary(
            scanned = 40,
            inserted = 0,
            duplicates = 0,
            oldestScannedAt = 1_500_000_000_000L,
        ).toPersianSummary()

        assertTrue(text.contains("هیچ تراکنشی از این پیامک‌ها ثبت نشد"))
    }

    @Test
    fun `older scanned messages without matching transactions suggest sender IDs`() {
        val scanned = 1_500_000_000_000L
        val text = SmsSyncSummary(
            scanned = 120,
            inserted = 3,
            duplicates = 117,
            oldestScannedAt = scanned,
            oldestInsertedAt = scanned + 20L * 24 * 60 * 60 * 1000,
        ).toPersianSummary()

        assertTrue(text.contains("قدیمی‌ترین تراکنش ثبت‌شده"))
        assertTrue(text.contains("تطبیق نداشتند"))
    }
}
