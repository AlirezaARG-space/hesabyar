package ir.hesabyar.app.data.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class TinyAsrEventParserTest {

    @Test
    fun `merges commit and partial events and replaces partial cleanly`() {
        val acc = TinyAsrTranscriptAccumulator()
        val s1 = acc.applyEventsJson(
            """[{"type":"partial","open":[{"text":"خرید"}],"tail":[{"text":"نان"}]}]"""
        )
        assertEquals("خرید نان", s1)

        val s2 = acc.applyEventsJson(
            """[{"type":"commit","words":[{"text":"خرید"},{"text":"نان"}]},{"type":"partial","open":[{"text":"سنگک"}],"tail":[]}]"""
        )
        assertEquals("خرید نان سنگک", s2)

        val s3 = acc.applyEventsJson(
            """[{"type":"replace","words":[{"text":"خرید"},{"text":"نان"},{"text":"سنگک"},{"text":".","join":true}]}]"""
        )
        assertEquals("خرید نان سنگک.", s3)
    }

    @Test
    fun `handles empty and malformed json safely`() {
        val acc = TinyAsrTranscriptAccumulator()
        assertEquals("", acc.applyEventsJson(null))
        assertEquals("", acc.applyEventsJson("[]"))
        assertEquals("", acc.applyEventsJson("{not-json"))
    }
}
