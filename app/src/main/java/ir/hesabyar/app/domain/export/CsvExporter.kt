package ir.hesabyar.app.domain.export

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliDate
import java.time.Instant
import java.time.ZoneId

/**
 * Builds the transaction CSV.
 *
 * The UTF-8 BOM is deliberate: without it Excel on Windows decodes the file as the legacy
 * ANSI code page and Persian text becomes mojibake. Values are quoted only when needed, and
 * cells starting with `=`, `+`, `-` or `@` are prefixed with an apostrophe to stop spreadsheet
 * formula injection.
 */
object CsvExporter {

    const val BOM = "\uFEFF"

    private val HEADER = listOf(
        "تاریخ شمسی",
        "تاریخ ISO",
        "حساب",
        "نوع",
        "روش پرداخت",
        "مبلغ (ریال)",
        "مبلغ (تومان)",
        "دسته‌بندی",
        "توضیحات",
        "منبع",
        "هش پیامک",
    )

    fun build(transactions: List<Transaction>): String {
        val builder = StringBuilder(BOM)
        builder.append(HEADER.joinToString(",") { escape(it) }).append("\r\n")

        transactions.sortedBy { it.timestamp }.forEach { transaction ->
            val jalali = JalaliDate.fromEpochMillis(transaction.timestamp)
            val iso = Instant.ofEpochMilli(transaction.timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
            val row = listOf(
                jalali.formatNumericLatin(),
                iso,
                transaction.accountName.orEmpty(),
                typeLabel(transaction.type),
                transaction.paymentMethodName.orEmpty(),
                transaction.amountRials.toString(),
                tomanValue(transaction.amountRials),
                transaction.categoryName.orEmpty(),
                transaction.description.orEmpty(),
                if (transaction.isManual) "دستی" else "پیامک بانک",
                transaction.rawSmsHash.orEmpty(),
            )
            builder.append(row.joinToString(",") { escape(it) }).append("\r\n")
        }
        return builder.toString()
    }

    private fun tomanValue(rials: Long): String {
        val whole = rials / 10
        val fraction = rials % 10
        return if (fraction == 0L) whole.toString() else "$whole.$fraction"
    }

    private fun typeLabel(type: TransactionType): String = when (type) {
        TransactionType.INCOME -> "درآمد"
        TransactionType.EXPENSE -> "هزینه"
        TransactionType.INTERNAL_TRANSFER -> "انتقال"
    }

    internal fun escape(value: String): String {
        val guarded = when {
            value.startsWith("=") || value.startsWith("+") ||
                value.startsWith("-") || value.startsWith("@") -> "'$value"
            else -> value
        }
        val needsQuotes = guarded.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
            guarded != guarded.trim()
        if (!needsQuotes) return guarded
        return "\"${guarded.replace("\"", "\"\"")}\""
    }
}
