package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.SmsInboxReader
import ir.hesabyar.app.domain.model.ParsedTransaction
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.sms.BankSmsSenders
import ir.hesabyar.app.domain.sms.SmsParser
import javax.inject.Inject
import javax.inject.Singleton

data class SmsSyncSummary(
    val scanned: Int = 0,
    val inserted: Int = 0,
    val duplicates: Int = 0,
    val queued: Int = 0,
    val ignored: Int = 0,
    val failed: Int = 0,
)

/**
 * One-shot historical import. The receiver handles live SMS; this handles the inbox.
 *
 * Every message is parsed locally. A message is only ingested when it both parses and
 * looks like a bank message — it names a bank, carries a reported balance / card hint,
 * comes from a known bank sender, or comes from a numeric short code. Unrelated personal
 * messages are ignored, and full bodies are never stored.
 */
@Singleton
class HistoricalSmsSyncUseCase @Inject constructor(
    private val reader: SmsInboxReader,
    private val ingest: IngestParsedSmsUseCase,
    private val preferencesRepository: PreferencesRepository,
) {

    suspend operator fun invoke(fromTimestamp: Long, toTimestamp: Long): SmsSyncSummary {
        val messages = reader.read(fromTimestamp, toTimestamp)
        val autoApplyBalance = preferencesRepository.autoApplySmsBalance.value
        var summary = SmsSyncSummary(scanned = messages.size)

        for (message in messages) {
            val parsed = SmsParser.parse(
                sender = message.address,
                body = message.body,
                receivedAt = message.date,
            )
            if (parsed == null) {
                summary = summary.copy(ignored = summary.ignored + 1)
                continue
            }
            if (!looksLikeBankMessage(message.address, parsed)) {
                summary = summary.copy(ignored = summary.ignored + 1)
                continue
            }
            summary = when (ingest(parsed, message.date, autoApplyBalance)) {
                is SmsIngestResult.Inserted -> summary.copy(inserted = summary.inserted + 1)
                is SmsIngestResult.Duplicate -> summary.copy(duplicates = summary.duplicates + 1)
                is SmsIngestResult.Queued -> summary.copy(queued = summary.queued + 1)
                is SmsIngestResult.Rejected -> summary.copy(failed = summary.failed + 1)
            }
        }
        return summary
    }

    /**
     * Keeps recall high without importing personal messages: bank SMS usually reveal a
     * bank name, a running balance, a card hint, or arrive from a numeric short code.
     */
    private fun looksLikeBankMessage(address: String, parsed: ParsedTransaction): Boolean {
        if (BankSmsSenders.isKnownBankSender(address)) return true
        if (parsed.bankName != null || parsed.balanceRials != null || parsed.lastFour != null) {
            return true
        }
        val digits = address.count { it.isDigit() }
        val letters = address.count { it.isLetter() }
        return digits >= 4 && letters == 0
    }
}
