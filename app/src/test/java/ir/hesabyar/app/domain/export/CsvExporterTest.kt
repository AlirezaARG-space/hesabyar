package ir.hesabyar.app.domain.export

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    private val transaction = Transaction(
        id = 1L,
        accountId = 2L,
        type = TransactionType.EXPENSE,
        amountRials = 1_234_567L,
        timestamp = 1_700_000_000_000L,
        description = "خرید, \"دفترچه\"",
        accountName = "بانک نمونه",
        categoryName = "لوازم",
        isManual = true,
    )

    @Test
    fun `file starts with a UTF-8 BOM and a Persian header`() {
        val csv = CsvExporter.build(listOf(transaction))

        assertTrue(csv.startsWith(CsvExporter.BOM))
        assertTrue(csv.removePrefix(CsvExporter.BOM).startsWith("تاریخ شمسی,تاریخ ISO,حساب,نوع"))
        assertTrue(csv.contains("\r\n"))
    }

    @Test
    fun `amount is exported in both Rials and Toman`() {
        val csv = CsvExporter.build(listOf(transaction))
        val row = csv.lineSequence().first { it.contains("1234567") }

        assertTrue(row.contains("1234567"))
        assertTrue(row.contains("123456.7"))
    }

    @Test
    fun `commas and quotes in a note are escaped`() {
        val csv = CsvExporter.build(listOf(transaction))

        assertTrue(csv.contains("\"خرید, \"\"دفترچه\"\"\""))
        assertFalse(csv.contains("خرید, \"دفترچه\""))
    }

    @Test
    fun `formula injection is neutralised`() {
        assertEquals("'=1+1", CsvExporter.escape("=1+1"))
        assertEquals("'+SUM(A1)", CsvExporter.escape("+SUM(A1)"))
        assertEquals("'@cmd", CsvExporter.escape("@cmd"))
        assertEquals("'-2", CsvExporter.escape("-2"))
    }

    @Test
    fun `newlines survive inside a quoted cell`() {
        assertEquals("\"خط اول\nخط دوم\"", CsvExporter.escape("خط اول\nخط دوم"))
    }

    @Test
    fun `transfer rows are labelled as transfers`() {
        val transfer = transaction.copy(
            type = TransactionType.INTERNAL_TRANSFER,
            categoryName = null,
            targetAccountId = 3L,
        )

        val csv = CsvExporter.build(listOf(transfer))

        assertTrue(csv.contains("انتقال"))
    }
}
