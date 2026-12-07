package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiMoneyTest {

    @Test
    fun `shows the same Rial amount in both units`() {
        assertEquals(
            BidiText.isolate("۱,۵۰۰,۰۰۰") + " ریال",
            UiMoney.display(1_500_000, AmountUnit.RIAL),
        )
        assertEquals(
            BidiText.isolate("۱۵۰,۰۰۰") + " تومان",
            UiMoney.display(1_500_000, AmountUnit.TOMAN),
        )
    }

    @Test
    fun `spells the amount in the selected unit`() {
        assertEquals("صد و پنجاه هزار تومان", UiMoney.words(1_500_000, AmountUnit.TOMAN))
        assertEquals("یک میلیون و پانصد هزار ریال", UiMoney.words(1_500_000, AmountUnit.RIAL))
    }

    @Test
    fun `preview combines grouped digits and Persian words`() {
        val preview = UiMoney.preview(1_000_000, AmountUnit.TOMAN)
        assertTrue(preview.contains("۱۰۰,۰۰۰"))
        assertTrue(preview.contains("صد هزار تومان"))
        assertTrue(preview.contains("—"))
    }

    @Test
    fun `prefills forms in the selected unit without separators`() {
        assertEquals("150000", UiMoney.inputValue(1_500_005, AmountUnit.TOMAN))
        assertEquals("1500005", UiMoney.inputValue(1_500_005, AmountUnit.RIAL))
        assertEquals("", UiMoney.inputValue(0, AmountUnit.TOMAN))
    }
}
