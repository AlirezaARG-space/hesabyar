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
        assertTrue(text.contains("گزینهٔ «همه»"))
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

    @Test
    fun `ignored messages are broken down by reason`() {
        val text = SmsSyncSummary(
            scanned = 10,
            duplicates = 3,
            ignored = 2,
            unparsed = 4,
            failed = 1,
        ).toPersianSummary()

        assertTrue(text.contains("نادیده‌گرفته: ۷"))
        assertTrue(text.contains("تجزیه‌نشده ۴"))
        assertTrue(text.contains("بدون تطبیق حساب ۲"))
        assertTrue(text.contains("نامعتبر ۱"))
    }

    @Test
    fun `new imports point at the all scope`() {
        val text = SmsSyncSummary(
            scanned = 10,
            inserted = 2,
            oldestScannedAt = 1_500_000_000_000L,
            oldestInsertedAt = 1_500_000_000_000L,
        ).toPersianSummary()

        assertTrue(text.contains("گزینهٔ «همه»"))
    }
}
