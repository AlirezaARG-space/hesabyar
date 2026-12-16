package ir.hesabyar.app.domain.debt

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtSmsMatcherTest {

    private fun debt(
        id: Long = 1L,
        accountId: Long? = 1L,
        total: Long = 10_000_000L,
        paid: Long = 0L,
        autoLinkSms: Boolean = true,
        kind: DebtKind = DebtKind.BANK,
    ) = Debt(
        id = id,
        title = "وام $id",
        kind = kind,
        accountId = accountId,
        totalAmountRials = total,
        paidAmountRials = paid,
        autoLinkSms = autoLinkSms,
    )

    @Test
    fun `loan and installment words mark an sms as a repayment`() {
        assertTrue(DebtSmsMatcher.looksLikeLoanPayment("قسط وام شما به مبلغ ۲,۰۰۰,۰۰۰ ریال کسر شد"))
        assertTrue(DebtSmsMatcher.looksLikeLoanPayment("پرداخت اقساط تسهیلات"))
        assertTrue(DebtSmsMatcher.looksLikeLoanPayment("بدهی شما تسویه شد"))
        assertTrue(DebtSmsMatcher.looksLikeLoanPayment("قرض این ماه"))
        // Arabic yeh/kaf in the message normalize to the same Persian keywords.
        assertTrue(DebtSmsMatcher.looksLikeLoanPayment("اقساط وام"))
    }

    @Test
    fun `ordinary card sms is not treated as a loan payment`() {
        assertFalse(DebtSmsMatcher.looksLikeLoanPayment("خرید از فروشگاه با کارت ۵۱۲۷ مبلغ ۵۰۰,۰۰۰ ریال"))
        assertFalse(DebtSmsMatcher.looksLikeLoanPayment("برداشت وجه نقد"))
        assertFalse(DebtSmsMatcher.looksLikeLoanPayment("انتقال کارت به کارت"))
    }

    @Test
    fun `a single auto link debt on the account is chosen`() {
        val debts = listOf(
            debt(id = 1L, accountId = 1L),
            debt(id = 2L, accountId = 2L),
        )

        assertEquals(1L, DebtSmsMatcher.pickAutoLinkDebt(debts, accountId = 1L)?.id)
    }

    @Test
    fun `two candidate debts on the same account are ambiguous and none is chosen`() {
        val debts = listOf(
            debt(id = 1L, accountId = 1L),
            debt(id = 2L, accountId = 1L),
        )

        assertNull(DebtSmsMatcher.pickAutoLinkDebt(debts, accountId = 1L))
    }

    @Test
    fun `disabled, settled, unlinked and other-account debts are ignored`() {
        val debts = listOf(
            debt(id = 1L, accountId = 1L, autoLinkSms = false),
            debt(id = 2L, accountId = 1L, total = 5_000_000L, paid = 5_000_000L),
            debt(id = 3L, accountId = null),
            debt(id = 4L, accountId = 2L),
        )

        assertNull(DebtSmsMatcher.pickAutoLinkDebt(debts, accountId = 1L))

        val mixed = debts + debt(id = 5L, accountId = 1L)
        assertEquals(5L, DebtSmsMatcher.pickAutoLinkDebt(mixed, accountId = 1L)?.id)
    }
}
