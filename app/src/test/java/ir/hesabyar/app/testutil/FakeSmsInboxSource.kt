package ir.hesabyar.app.testutil

import ir.hesabyar.app.data.sms.InboxSms
import ir.hesabyar.app.data.sms.SmsInboxSource

class FakeSmsInboxSource(
    private val messages: List<InboxSms> = emptyList(),
) : SmsInboxSource {
    var reads: Int = 0
        private set

    override suspend fun read(fromTimestamp: Long, toTimestamp: Long): List<InboxSms> {
        reads += 1
        return messages
    }
}
