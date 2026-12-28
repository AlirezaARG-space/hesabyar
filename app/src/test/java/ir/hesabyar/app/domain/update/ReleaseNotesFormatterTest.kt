package ir.hesabyar.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesFormatterTest {

    @Test
    fun `markdown headings bullets links and images become plain text`() {
        val raw = """
            ## تازه‌ها
            - **دسته‌بندی‌های جدید** برای خرید اینترنتی
            - [راهنمای کامل](https://example.com/guide)
            ![screenshot](https://example.com/image.png)
            `کد` ساده
        """.trimIndent()

        val text = ReleaseNotesFormatter.plainText(raw)!!

        assertTrue(text.contains("تازه‌ها"))
        assertTrue(text.contains("• دسته‌بندی‌های جدید برای خرید اینترنتی"))
        assertTrue(text.contains("راهنمای کامل"))
        assertTrue(text.contains("کد ساده"))
        assertFalse(text.contains("##"))
        assertFalse(text.contains("**"))
        assertFalse(text.contains("https://"))
        assertFalse(text.contains("screenshot"))
    }

    @Test
    fun `blank input returns null and long notes are truncated`() {
        assertNull(ReleaseNotesFormatter.plainText(null))
        assertNull(ReleaseNotesFormatter.plainText("   \n  "))
        assertNull(ReleaseNotesFormatter.plainText("![only image](https://example.com/a.png)"))

        val long = "الف ".repeat(500)
        val text = ReleaseNotesFormatter.plainText(long, maxLength = 50)!!
        assertEquals(51, text.length)
        assertTrue(text.endsWith("…"))
    }

    @Test
    fun `blank lines collapse so the dialog stays compact`() {
        val text = ReleaseNotesFormatter.plainText("یک\n\n\n\nدو")!!
        assertEquals("یک\n\nدو", text)
    }
}
