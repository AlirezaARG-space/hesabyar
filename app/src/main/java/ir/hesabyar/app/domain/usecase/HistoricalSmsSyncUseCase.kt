package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.SmsInboxReader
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
 * Only known bank senders are parsed, keeping unrelated personal messages untouched.
 */
@Singleton
class HistoricalSmsSyncUseCase @Inject constructor(
    private val reader: SmsInboxReader,
    private val ingest: IngestParsedSmsUseCase,
) {

    suspend operator fun invoke(fromTimestamp: Long, toTimestamp: Long): SmsSyncSummary {
        val messages = reader.read(fromTimestamp, toTimestamp)
        var summary = SmsSyncSummary(scanned = messages.size)

        for (message in messages) {
            if (!BankSmsSenders.isKnownBankSender(message.address)) {
                summary = summary.copy(ignored = summary.ignored + 1)
                continue
            }
            val parsed = SmsParser.parse(
                sender = message.address,
                body = message.body,
                receivedAt = message.date,
            )
            if (parsed == null) {
                summary = summary.copy(ignored = summary.ignored + 1)
                continue
            }
            summary = when (ingest(parsed, message.date)) {
                is SmsIngestResult.Inserted -> summary.copy(inserted = summary.inserted + 1)
                is SmsIngestResult.Duplicate -> summary.copy(duplicates = summary.duplicates + 1)
                is SmsIngestResult.Queued -> summary.copy(queued = summary.queued + 1)
                is SmsIngestResult.Rejected -> summary.copy(failed = summary.failed + 1)
            }
        }
        return summary
    }
}
