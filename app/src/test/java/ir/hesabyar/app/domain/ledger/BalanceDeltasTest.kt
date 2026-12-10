package ir.hesabyar.app.domain.ledger

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceDeltasTest {

    @Test
    fun `expense lowers the source and income raises it`() {
        val expense = transaction(type = TransactionType.EXPENSE, amount = 2_500_000L)
        val income = transaction(type = TransactionType.INCOME, amount = 2_500_000L)

        assertEquals(listOf(AccountDelta(1L, -2_500_000L)), BalanceDeltas.forTransaction(expense))
        assertEquals(listOf(AccountDelta(1L, 2_500_000L)), BalanceDeltas.forTransaction(income))
    }

    @Test
    fun `transfer moves the same amount out of source and into destination`() {
        val transfer = transaction(
            type = TransactionType.INTERNAL_TRANSFER,
            amount = 4_000_000L,
            targetAccountId = 2L,
        )

        val deltas = BalanceDeltas.forTransaction(transfer)

        assertEquals(2, deltas.size)
        assertEquals(-4_000_000L, deltas.first { it.accountId == 1L }.deltaRials)
        assertEquals(4_000_000L, deltas.first { it.accountId == 2L }.deltaRials)
        assertEquals(0L, deltas.sumOf { it.deltaRials })
    }

    @Test
    fun `reversing a transfer with the repository sign restores both balances`() {
        val transfer = transaction(
            type = TransactionType.INTERNAL_TRANSFER,
            amount = 4_000_000L,
            targetAccountId = 2L,
        )

        val applied = BalanceDeltas.forTransaction(transfer).associate { it.accountId to it.deltaRials }
        val reverted = BalanceDeltas.forTransaction(transfer)
            .associate { it.accountId to it.deltaRials * -1L }

        assertEquals(0L, applied.getValue(1L) + reverted.getValue(1L))
        assertEquals(0L, applied.getValue(2L) + reverted.getValue(2L))
    }

    private fun transaction(
        type: TransactionType,
        amount: Long,
        targetAccountId: Long? = null,
    ) = Transaction(
        id = 1L,
        accountId = 1L,
        targetAccountId = targetAccountId,
        type = type,
        amountRials = amount,
        timestamp = 1_700_000_000_000L,
    )
}
