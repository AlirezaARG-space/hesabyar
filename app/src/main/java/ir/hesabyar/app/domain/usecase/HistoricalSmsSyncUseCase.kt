package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.SmsInboxReader
import ir.hesabyar.app.domain.repository.PreferencesRepository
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
 * Every message is parsed locally and only ingested when its sender ID is registered on an
 * account. Messages from unknown senders are dropped — they are never stored — and a
 * bank-like unknown sender is remembered as a suggestion in Settings.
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
            summary = when (ingest(parsed, message.date, autoApplyBalance)) {
                is SmsIngestResult.Inserted -> summary.copy(inserted = summary.inserted + 1)
                is SmsIngestResult.Duplicate -> summary.copy(duplicates = summary.duplicates + 1)
                is SmsIngestResult.Queued -> summary.copy(queued = summary.queued + 1)
                is SmsIngestResult.Ignored -> summary.copy(ignored = summary.ignored + 1)
                is SmsIngestResult.Rejected -> summary.copy(failed = summary.failed + 1)
            }
        }
        return summary
    }
}
