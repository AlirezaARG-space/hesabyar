package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.SmsInboxSource
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.sms.SmsParser
import javax.inject.Inject
import javax.inject.Singleton

data class SmsSyncSummary(
    val scanned: Int = 0,
    val inserted: Int = 0,
    val duplicates: Int = 0,
    val queued: Int = 0,
    /** Parsed cleanly but belongs to no configured account/sender. */
    val ignored: Int = 0,
    /** The parser could not turn this message into a transaction (OTP, promo, unsupported format). */
    val unparsed: Int = 0,
    /** Parsed but rejected (for example a zero/overflowing amount). */
    val failed: Int = 0,
    /** Receive time of the oldest message the reader returned; proves how far back it went. */
    val oldestScannedAt: Long? = null,
    /** Timestamp of the oldest transaction actually imported, to separate reading from routing. */
    val oldestInsertedAt: Long? = null,
)

/**
 * One-shot historical import. The receiver handles live SMS; this handles the inbox.
 *
 * The whole inbox is scanned, from the first message the device received up to now, so an
 * account that was added later still gets its full history backfilled. Every message is
 * parsed locally and only ingested when its sender ID is registered on an account (or, as a
 * fallback, when its account suffix matches one). Messages from unknown senders are dropped
 * — they are never stored — and a bank-like unknown sender is remembered as a suggestion in
 * Settings.
 */
@Singleton
class HistoricalSmsSyncUseCase @Inject constructor(
    private val reader: SmsInboxSource,
    private val ingest: IngestParsedSmsUseCase,
    private val preferencesRepository: PreferencesRepository,
) {

    suspend operator fun invoke(nowMillis: Long = System.currentTimeMillis()): SmsSyncSummary {
        // Epoch 0 is before any real SMS timestamp, so nothing in the inbox is skipped.
        // The small grace window keeps network-stamped SMS that are ahead of the clock.
        val messages = reader.read(0L, nowMillis + SYNC_GRACE_MS)
        val autoApplyBalance = preferencesRepository.autoApplySmsBalance.value
        var summary = SmsSyncSummary(
            scanned = messages.size,
            oldestScannedAt = messages.minOfOrNull { it.date },
        )

        for (message in messages) {
            val parsed = SmsParser.parse(
                sender = message.address,
                body = message.body,
                receivedAt = message.date,
            )
            if (parsed == null) {
                summary = summary.copy(unparsed = summary.unparsed + 1)
                continue
            }
            summary = when (val result = ingest(parsed, message.date, autoApplyBalance)) {
                is SmsIngestResult.Inserted -> {
                    val oldest = summary.oldestInsertedAt
                    summary.copy(
                        inserted = summary.inserted + 1,
                        oldestInsertedAt = if (oldest == null || parsed.timestamp < oldest) {
                            parsed.timestamp
                        } else {
                            oldest
                        },
                    )
                }
                is SmsIngestResult.Duplicate -> summary.copy(duplicates = summary.duplicates + 1)
                is SmsIngestResult.Queued -> summary.copy(queued = summary.queued + 1)
                is SmsIngestResult.Ignored -> summary.copy(ignored = summary.ignored + 1)
                is SmsIngestResult.Rejected -> summary.copy(failed = summary.failed + 1)
            }
        }
        return summary
    }

    private companion object {
        const val SYNC_GRACE_MS = 5L * 60L * 1000L
    }
}
