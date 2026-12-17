package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.InboxSms
import ir.hesabyar.app.testutil.FakeSmsInboxSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadSmsSenderCandidatesUseCaseTest {

    private val melliBody = """
        بانک ملی ایران
        برداشت: 1,500,000 ریال
        حساب: 0105...89
        مانده: 45,200,000 ریال
        1403/08/12 14:30
    """.trimIndent()

    private val mellatBody = """
        بانک ملت
        واریز: 25,000,000 ریال
        مانده: 70,200,000 ریال
    """.trimIndent()

    @Test
    fun `groups bank senders, detects their bank and ignores personal numbers`() = runTest {
        val inbox = FakeSmsInboxSource(
            listOf(
                InboxSms("9830009417", melliBody, 1_731_000_000_000L),
                InboxSms("+989830009417", melliBody, 1_731_000_100_000L),
                InboxSms("9830009417", "رمز پویا: 12345", 1_731_000_200_000L),
                InboxSms(
                    "9830001111",
                    mellatBody,
                    1_731_000_300_000L,
                ),
                InboxSms(
                    "10009999",
                    "برداشت: 500,000 ریال\nمانده: 1,000,000 ریال",
                    1_731_000_400_000L,
                ),
            ),
        )
        val useCase = LoadSmsSenderCandidatesUseCase(inbox, Dispatchers.Unconfined)

        val result = useCase(nowMillis = 1_731_000_500_000L)

        assertEquals(1, inbox.reads)
        assertEquals(2, result.size)
        val melli = result.first()
        assertEquals("بانک ملی ایران", melli.bankName)
        assertEquals(3, melli.messageCount)
        assertTrue(melli.sender.endsWith("9830009417"))
        val mellat = result.last()
        assertEquals("بانک ملت", mellat.bankName)
        assertEquals(1, mellat.messageCount)
        assertEquals("9830001111", mellat.sender)
    }

    @Test
    fun `sender ids that only appear in personal messages are never offered`() = runTest {
        val inbox = FakeSmsInboxSource(
            listOf(
                InboxSms(
                    "09121234567",
                    "سلام، 200,000 تومان کارت به کارت کردم",
                    1_731_000_000_000L,
                ),
                InboxSms(
                    "10009999",
                    "برداشت: 500,000 ریال\nمانده: 1,000,000 ریال",
                    1_731_000_100_000L,
                ),
            ),
        )

        val result = LoadSmsSenderCandidatesUseCase(inbox, Dispatchers.Unconfined)(nowMillis = 1_731_000_500_000L)

        assertTrue(result.isEmpty())
    }

    @Test
    fun `an empty inbox yields no candidates`() = runTest {
        val result = LoadSmsSenderCandidatesUseCase(FakeSmsInboxSource(), Dispatchers.Unconfined)(nowMillis = 5_000L)

        assertTrue(result.isEmpty())
        assertNull(result.firstOrNull())
    }
}
