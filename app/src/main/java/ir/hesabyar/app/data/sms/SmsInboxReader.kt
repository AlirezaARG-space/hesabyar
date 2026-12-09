package ir.hesabyar.app.data.sms

import android.content.Context
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class InboxSms(
    val address: String,
    val body: String,
    val date: Long,
)

/**
 * Reads the device SMS inbox through `ContentResolver`.
 *
 * Only the four columns the parser needs are projected. Messages are never logged and
 * the caller is responsible for filtering to known bank senders.
 *
 * The query walks newest-first and is then reversed, so [MAX_MESSAGES] truncates the
 * oldest part of the window. An inbox with more messages than the cap would otherwise
 * hide today's SMS behind months of older ones.
 */
@Singleton
class SmsInboxReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun read(fromTimestamp: Long, toTimestamp: Long): List<InboxSms> =
        withContext(Dispatchers.IO) {
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
            )
            val selection = "${Telephony.Sms.DATE} BETWEEN ? AND ?"
            val selectionArgs = arrayOf(fromTimestamp.toString(), toTimestamp.toString())
            // Newest first: the MAX_MESSAGES cap must drop old messages, never today's.
            val sortOrder = "${Telephony.Sms.DATE} DESC"

            val messages = mutableListOf<InboxSms>()
            try {
                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder,
                )?.use { cursor ->
                    val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

                    while (cursor.moveToNext() && messages.size < MAX_MESSAGES) {
                        val address = cursor.getString(addressIndex) ?: continue
                        val body = cursor.getString(bodyIndex) ?: continue
                        val date = cursor.getLong(dateIndex)
                        messages += InboxSms(address = address, body = body, date = date)
                    }
                }
            } catch (_: SecurityException) {
                // Permission revoked between the check and the query: return nothing.
                return@withContext emptyList()
            } catch (_: RuntimeException) {
                return@withContext emptyList()
            }
            // Ingest expects oldest-first so the newest `مانده` is applied last.
            messages.asReversed()
        }

    private companion object {
        const val MAX_MESSAGES = 5_000
    }
}
