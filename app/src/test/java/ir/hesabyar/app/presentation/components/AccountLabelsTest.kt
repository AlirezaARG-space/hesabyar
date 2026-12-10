package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.model.Account
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AccountLabelsTest {

    private fun account(lastFour: String) = Account(
        id = 1L,
        bankName = "بانک ملی ایران",
        cardNumber = "603799000000$lastFour",
        colorHex = "#B71C1C",
    )

    @Test
    fun `two cards of the same bank get distinct labels`() {
        val first = account("4663").cardLabel()
        val second = account("3489").cardLabel()

        assertEquals("ملی ۴۶۶۳", first)
        assertEquals("ملی ۳۴۸۹", second)
        assertNotEquals(first, second)
    }

    @Test
    fun `unknown bank keeps its own name without the بانک prefix`() {
        assertEquals("سرمایه ۱۱۲۲", cardLabel("بانک سرمایه", "1122"))
    }
}
