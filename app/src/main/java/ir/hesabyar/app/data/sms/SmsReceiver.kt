package ir.hesabyar.app.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import dagger.hilt.android.AndroidEntryPoint
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.sms.SmsParser
import ir.hesabyar.app.domain.sync.SmsSyncSource
import ir.hesabyar.app.domain.usecase.IngestParsedSmsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives live bank SMS and ingests them without waking any network component.
 *
 * The full body is never logged; it is parsed, reduced to a [ParsedTransaction], and the
 * raw hash is used for deduplication.
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject
    lateinit var ingest: IngestParsedSmsUseCase

    @Inject
    lateinit var smsSyncSource: SmsSyncSource

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isEmpty()) return

        val sender = parts.first().originatingAddress ?: return
        val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
        if (body.isBlank()) return
        val timestamp = parts.first().timestampMillis

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val parsed = SmsParser.parse(sender, body, timestamp) ?: return@launch
                smsSyncSource.emit(parsed)
                ingest(
                    parsed = parsed,
                    receivedAt = System.currentTimeMillis(),
                    autoApplyBalance = preferencesRepository.autoApplySmsBalance.value,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
