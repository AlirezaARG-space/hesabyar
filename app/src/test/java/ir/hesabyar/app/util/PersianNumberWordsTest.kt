package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianNumberWordsTest {

    @Test
    fun `spells small and round numbers`() {
        assertEquals("صفر", PersianNumberWords.toWords(0))
        assertEquals("هفت", PersianNumberWords.toWords(7))
        assertEquals("بیست و یک", PersianNumberWords.toWords(21))
        assertEquals("صد و پنجاه هزار", PersianNumberWords.toWords(150_000))
    }

    @Test
    fun `uses the idiomatic short form for one thousand`() {
        assertEquals("هزار", PersianNumberWords.toWords(1_000))
        assertEquals("یک میلیون", PersianNumberWords.toWords(1_000_000))
    }

    @Test
    fun `joins every scale with the Persian conjunction`() {
        assertEquals(
            "یک میلیارد و دویست و سی و چهار میلیون و پانصد و شصت و هفت هزار و هشتصد و نود",
            PersianNumberWords.toWords(1_234_567_890),
        )
    }

    @Test
    fun `keeps negative amounts readable`() {
        assertEquals("منفی هزار و پانصد", PersianNumberWords.toWords(-1_500))
    }
}
