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

/** Read access to the device inbox, injectable so historical sync can be unit-tested. */
interface SmsInboxSource {
    /** Messages in [fromTimestamp]..[toTimestamp], oldest first. */
    suspend fun read(fromTimestamp: Long, toTimestamp: Long): List<InboxSms>
}

/**
 * Reads the device SMS inbox through `ContentResolver`.
 *
 * Only the three columns the parser needs are projected. Messages are never logged and
 * the caller is responsible for filtering to known bank senders.
 *
 * Every message in the requested range is returned: the historical import starts at the
 * first message the device ever received, so truncating the result would silently lose
 * older transactions. The query walks newest-first and is then reversed, because ingest
 * expects oldest-first so the newest `مانده` wins.
 */
@Singleton
class SmsInboxReader @Inject constructor(
    @ApplicationContext private val context: Context,
) : SmsInboxSource {

    override suspend fun read(fromTimestamp: Long, toTimestamp: Long): List<InboxSms> =
        withContext(Dispatchers.IO) {
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
            )
            val selection = "${Telephony.Sms.DATE} BETWEEN ? AND ?"
            val selectionArgs = arrayOf(fromTimestamp.toString(), toTimestamp.toString())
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

                    while (cursor.moveToNext()) {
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
}
