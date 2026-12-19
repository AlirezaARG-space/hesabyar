package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.SmsInboxSource
import ir.hesabyar.app.di.CpuDispatcher
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.SmsSenderCandidate
import ir.hesabyar.app.domain.sms.BankMessageHeuristics
import ir.hesabyar.app.domain.sms.BankSmsSenders
import ir.hesabyar.app.domain.sms.SmsParser
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.domain.sms.SmsTextNormalizer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Scans the device inbox and returns the bank SMS sender IDs the user can attach to an account.
 *
 * This powers the „select sender from SMS" picker. Every message is parsed locally with
 * [SmsParser]; only addresses that look like bank senders (known bank sender, recognised bank
 * name in the body, or a parsed bank message) are returned. Raw bodies are reduced in memory to
 * a sender ID, a bank name guess and a message count — nothing from the body is persisted,
 * logged or handed to the UI. Messages from unknown/personal senders are ignored, so a friend's
 * receipt is never offered as a bank sender. Senders with fewer than
 * [BankSmsSenders.MIN_BANK_SENDER_MESSAGES] (1 or 2) messages are excluded as noise; the manual
 * entry row still covers legitimate senders the scan cannot see yet.
 */
@Singleton
class LoadSmsSenderCandidatesUseCase @Inject constructor(
    private val inbox: SmsInboxSource,
    @CpuDispatcher private val computeDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(nowMillis: Long = System.currentTimeMillis()): List<SmsSenderCandidate> {
        val messages = inbox.read(0L, nowMillis + SYNC_GRACE_MS)
        return withContext(computeDispatcher) {
            val groups = LinkedHashMap<String, SenderAggregate>()
            for (message in messages) {
                val address = message.address.trim()
                if (address.isEmpty()) continue
                val normalized = SmsSenderIds.normalize(address) ?: continue
                val key = SmsSenderIds.identity(normalized)
                if (key.isEmpty()) continue

                val parsed = SmsParser.parse(
                    sender = address,
                    body = message.body,
                    receivedAt = message.date,
                )
                val bankLike = if (parsed != null) {
                    BankMessageHeuristics.isLikelyBankMessage(parsed)
                } else {
                    BankSmsSenders.isKnownBankSender(address)
                }
                if (!bankLike) continue

                val bankName = parsed?.bankName
                    ?: BankSmsSenders.nameFor(address)
                    ?: bankNameFromBody(message.body)

                val existing = groups[key]
                if (existing == null) {
                    groups[key] = SenderAggregate(normalized, bankName, 1, message.date)
                } else {
                    existing.count += 1
                    if (message.date >= existing.lastSeenAt) {
                        existing.lastSeenAt = message.date
                        existing.sender = normalized
                    }
                    if (existing.bankName == null && bankName != null) {
                        existing.bankName = bankName
                    }
                }
            }

            groups.values
                .filter { group -> BankSmsSenders.hasEnoughBankMessages(group.count) }
                .map { group ->
                    SmsSenderCandidate(
                        sender = group.sender,
                        bankName = group.bankName,
                        messageCount = group.count,
                        lastSeenAt = group.lastSeenAt,
                    )
                }
                .sortedWith(
                    compareBy<SmsSenderCandidate> { it.bankName == null }
                        .thenByDescending { it.messageCount }
                        .thenBy { it.sender },
                )
        }
    }

    private data class SenderAggregate(
        var sender: String,
        var bankName: String?,
        var count: Int,
        var lastSeenAt: Long,
    )

    /** Best-effort bank name for non-transaction bank notices (e.g. OTP from a known bank ID). */
    private fun bankNameFromBody(body: String): String? {
        val text = SmsTextNormalizer.normalize(body)
        return IranianBanks.all.firstOrNull { bank ->
            text.contains(SmsTextNormalizer.normalize(bank.nameFa)) ||
                (
                    bank.shortNameFa.length >= 3 &&
                        text.contains("بانک") &&
                        text.contains(SmsTextNormalizer.normalize(bank.shortNameFa))
                    )
        }?.nameFa
    }

    private companion object {
        const val SYNC_GRACE_MS = 5L * 60L * 1000L
    }
}
