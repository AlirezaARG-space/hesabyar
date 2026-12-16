package ir.hesabyar.app.presentation.debts

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeDebtRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DebtsViewModelTest {

    private val today = JalaliDate.today()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun account(
        id: Long = 1L,
        bank: String = "بانک ملی ایران",
        card: String = "6037991234565127",
    ) = Account(
        id = id,
        bankName = bank,
        cardNumber = card,
        colorHex = "#00897B",
    )

    private fun debt(
        id: Long = 1L,
        title: String = "وام مسکن",
        kind: DebtKind = DebtKind.BANK,
        accountId: Long? = 1L,
        total: Long = 10_000_000L,
        paid: Long = 2_000_000L,
        isContinuous: Boolean = false,
        dueDate: JalaliDate? = today.plusDays(5),
        createdAt: Long = 1_000L,
    ) = Debt(
        id = id,
        title = title,
        creditor = null,
        kind = kind,
        accountId = accountId,
        totalAmountRials = total,
        paidAmountRials = paid,
        isContinuous = isContinuous,
        dueTimestamp = if (isContinuous) null else dueDate?.startOfDayMillis(),
        createdAt = createdAt,
    )

    private class Harness(
        val viewModel: DebtsViewModel,
        val debts: FakeDebtRepository,
        val preferences: FakePreferencesRepository,
        val transactions: FakeTransactionRepository,
    )

    private fun build(
        debts: List<Debt> = emptyList(),
        accounts: List<Account> = listOf(account()),
        preferences: FakePreferencesRepository = FakePreferencesRepository(),
    ): Harness {
        val repository = FakeDebtRepository(debts)
        val transactionRepository = FakeTransactionRepository()
        val viewModel = DebtsViewModel(
            debtRepository = repository,
            accountRepository = FakeAccountRepository(accounts),
            transactionRepository = transactionRepository,
            preferencesRepository = preferences,
        )
        return Harness(viewModel, repository, preferences, transactionRepository)
    }

    @Test
    fun `empty state has no debts`() = runTest {
        val h = build()
        val state = h.viewModel.uiState.first { !it.isLoading }

        assertTrue(state.rows.isEmpty())
        assertFalse(state.summary.hasDebts)
        assertEquals(0L, state.summary.remainingRials)
    }

    @Test
    fun `bank debt with a linked account and due date is saved and mapped to a row`() = runTest {
        val h = build()
        h.viewModel.uiState.first { !it.isLoading }

        h.viewModel.saveDebt(
            id = 0L,
            title = "  وام مسکن  ",
            creditor = "  بانک ملی  ",
            kind = DebtKind.BANK,
            accountId = 1L,
            totalRials = 10_000_000L,
            paidRials = 2_000_000L,
            isContinuous = false,
            dueDate = today.plusDays(5),
        )

        val stored = h.viewModel.uiState.first { it.rows.isNotEmpty() }.rows.single()
        val saved = h.debts.debts().single()
        assertEquals("وام مسکن", saved.title)
        assertEquals("بانک ملی", saved.creditor)
        assertEquals(DebtKind.BANK, saved.kind)
        assertEquals(1L, saved.accountId)
        assertEquals(10_000_000L, saved.totalAmountRials)
        assertEquals(2_000_000L, saved.paidAmountRials)
        assertFalse(saved.isContinuous)
        assertEquals(today.plusDays(5).startOfDayMillis(), saved.dueTimestamp)
        assertTrue(saved.createdAt > 0L)

        assertEquals("وام مسکن", stored.title)
        assertEquals("بانک ملی ایران ۵۱۲۷", stored.accountLabel)
        assertEquals(8_000_000L, stored.remainingRials)
        assertEquals(20, stored.paidPercent)
        assertEquals(5L, stored.daysLeft)
        assertFalse(stored.isOverdue)
        assertFalse(stored.isSettled)
    }

    @Test
    fun `personal continuous debt has no due date and ignores the account link`() = runTest {
        val h = build()
        h.viewModel.uiState.first { !it.isLoading }

        h.viewModel.saveDebt(
            id = 0L,
            title = "قرض از دوست",
            creditor = "علی",
            kind = DebtKind.PERSONAL,
            accountId = 1L,
            totalRials = 5_000_000L,
            paidRials = 0L,
            isContinuous = true,
            dueDate = today.plusDays(3),
        )

        val row = h.viewModel.uiState.first { it.rows.isNotEmpty() }.rows.single()
        val saved = h.debts.debts().single()
        assertNull(saved.accountId)
        assertTrue(saved.isContinuous)
        assertNull(saved.dueTimestamp)
        assertEquals(DebtKind.PERSONAL, saved.kind)
        assertTrue(row.isContinuous)
        assertNull(row.dueDate)
        assertNull(row.daysLeft)
        assertNull(row.accountLabel)
        assertFalse(row.isOverdue)
        assertEquals(5_000_000L, row.remainingRials)
    }

    @Test
    fun `a due-dated debt without a date is rejected`() = runTest {
        val h = build()
        h.viewModel.uiState.first { !it.isLoading }

        val event = async(start = CoroutineStart.UNDISPATCHED) { h.viewModel.events.first() }
        h.viewModel.saveDebt(
            id = 0L,
            title = "وام",
            creditor = null,
            kind = DebtKind.BANK,
            accountId = 1L,
            totalRials = 1_000_000L,
            paidRials = 0L,
            isContinuous = false,
            dueDate = null,
        )

        assertTrue(event.await().contains("سررسید"))
        assertTrue(h.debts.debts().isEmpty())
    }

    @Test
    fun `invalid inputs are rejected without saving`() = runTest {
        val h = build()
        h.viewModel.uiState.first { !it.isLoading }

        h.viewModel.saveDebt(0L, "  ", null, DebtKind.PERSONAL, null, 1_000L, 0L, true, null)
        h.viewModel.saveDebt(0L, "قرض", null, DebtKind.PERSONAL, null, 0L, 0L, true, null)
        h.viewModel.saveDebt(0L, "قرض", null, DebtKind.PERSONAL, null, 1_000L, -5L, true, null)
        h.viewModel.saveDebt(0L, "قرض", null, DebtKind.PERSONAL, null, 1_000L, 1_001L, true, null)
        assertTrue(h.debts.debts().isEmpty())
    }

    @Test
    fun `an unknown account link is dropped instead of failing`() = runTest {
        val h = build()
        h.viewModel.uiState.first { !it.isLoading }

        h.viewModel.saveDebt(
            id = 0L,
            title = "وام",
            creditor = null,
            kind = DebtKind.BANK,
            accountId = 99L,
            totalRials = 1_000_000L,
            paidRials = 0L,
            isContinuous = false,
            dueDate = today,
        )

        assertNull(h.debts.debts().single().accountId)
    }

    @Test
    fun `editing keeps the id and creation time`() = runTest {
        val h = build(listOf(debt(id = 5L, title = "قدیمی", createdAt = 777L)))
        val before = h.viewModel.uiState.first { it.rows.isNotEmpty() }.rows.single()
        assertEquals(777L, before.createdAt)
        assertEquals(5L, before.id)

        h.viewModel.saveDebt(
            id = before.id,
            title = "جدید",
            creditor = null,
            kind = DebtKind.BANK,
            accountId = 1L,
            totalRials = 12_000_000L,
            paidRials = 3_000_000L,
            isContinuous = false,
            dueDate = today.plusDays(10),
            createdAt = before.createdAt,
        )

        val stored = h.debts.debts().single()
        assertEquals(5L, stored.id)
        assertEquals("جدید", stored.title)
        assertEquals(777L, stored.createdAt)
        assertEquals(12_000_000L, stored.totalAmountRials)
    }

    @Test
    fun `payments accumulate, settle the debt and reject overpayment`() = runTest {
        val h = build(listOf(debt(id = 1L, total = 10_000_000L, paid = 8_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        h.viewModel.addPayment(1L, 1_000_000L)
        val partial = h.viewModel.uiState.first { it.rows.single().paidRials == 9_000_000L }
        assertEquals(1_000_000L, partial.rows.single().remainingRials)
        assertEquals(90, partial.rows.single().paidPercent)
        assertFalse(partial.rows.single().isSettled)

        // More than what remains: rejected, nothing changes.
        h.viewModel.addPayment(1L, 2_000_000L)
        assertEquals(9_000_000L, h.debts.debts().single().paidAmountRials)

        val event = async(start = CoroutineStart.UNDISPATCHED) { h.viewModel.events.first() }
        h.viewModel.addPayment(1L, 1_000_000L)
        assertEquals("بدهی تسویه شد.", event.await())

        val settled = h.viewModel.uiState.first { it.rows.single().isSettled }
        assertEquals(0L, settled.rows.single().remainingRials)
        assertEquals(100, settled.rows.single().paidPercent)
        assertEquals(0, settled.summary.activeCount)

        // A settled debt cannot be paid again.
        h.viewModel.addPayment(1L, 100_000L)
        assertEquals(10_000_000L, h.debts.debts().single().paidAmountRials)
    }

    @Test
    fun `non-positive payments are ignored`() = runTest {
        val h = build(listOf(debt(id = 1L, total = 10_000_000L, paid = 2_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        h.viewModel.addPayment(1L, 0L)
        h.viewModel.addPayment(1L, -500L)

        assertEquals(2_000_000L, h.debts.debts().single().paidAmountRials)
        assertTrue(h.transactions.getAll().isEmpty())
    }

    @Test
    fun `a payment without an account does not create a transaction`() = runTest {
        val h = build(listOf(debt(id = 1L, total = 10_000_000L, paid = 2_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        h.viewModel.addPayment(1L, 1_000_000L)

        assertEquals(3_000_000L, h.debts.debts().single().paidAmountRials)
        assertTrue(h.transactions.getAll().isEmpty())
    }

    @Test
    fun `paying from an account records an expense transaction for the same amount`() = runTest {
        val h = build(listOf(debt(id = 1L, title = "وام مسکن", total = 10_000_000L, paid = 2_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        h.viewModel.addPayment(1L, 1_500_000L, fromAccountId = 1L)

        assertEquals(3_500_000L, h.debts.debts().single().paidAmountRials)
        val transaction = h.transactions.getAll().single()
        assertEquals(1L, transaction.accountId)
        assertEquals(TransactionType.EXPENSE, transaction.type)
        assertEquals(1_500_000L, transaction.amountRials)
        assertNull(transaction.categoryId)
        assertTrue(transaction.isManual)
        assertEquals("بازپرداخت بدهی — وام مسکن", transaction.description)
        assertTrue(transaction.timestamp > 0L)
    }

    @Test
    fun `settling from an account records the expense and reports both`() = runTest {
        val h = build(listOf(debt(id = 1L, total = 10_000_000L, paid = 9_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        val event = async(start = CoroutineStart.UNDISPATCHED) { h.viewModel.events.first() }
        h.viewModel.addPayment(1L, 1_000_000L, fromAccountId = 1L)

        assertEquals("بدهی تسویه شد و پرداخت از حساب ثبت شد.", event.await())
        val row = h.viewModel.uiState.first { it.rows.single().isSettled }.rows.single()
        assertEquals(100, row.paidPercent)
        val transaction = h.transactions.getAll().single()
        assertEquals(TransactionType.EXPENSE, transaction.type)
        assertEquals(1_000_000L, transaction.amountRials)
    }

    @Test
    fun `an unknown or inactive account rejects the linked payment and creates nothing`() = runTest {
        val h = build(
            debts = listOf(debt(id = 1L, total = 10_000_000L, paid = 2_000_000L)),
            accounts = listOf(
                account(id = 1L),
                Account(
                    id = 2L,
                    bankName = "بانک ملی ایران",
                    cardNumber = "6037990000001111",
                    colorHex = "#00897B",
                    isActive = false,
                ),
            ),
        )
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        h.viewModel.addPayment(1L, 1_000_000L, fromAccountId = 99L)
        h.viewModel.addPayment(1L, 1_000_000L, fromAccountId = 2L)

        assertEquals(2_000_000L, h.debts.debts().single().paidAmountRials)
        assertTrue(h.transactions.getAll().isEmpty())
    }

    @Test
    fun `overpaying from an account is rejected before any transaction is created`() = runTest {
        val h = build(listOf(debt(id = 1L, total = 10_000_000L, paid = 2_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }

        val event = async(start = CoroutineStart.UNDISPATCHED) { h.viewModel.events.first() }
        h.viewModel.addPayment(1L, 9_000_000L, fromAccountId = 1L)

        assertEquals("مبلغ پرداخت از باقی‌ماندهٔ بدهی بیشتر است.", event.await())
        assertEquals(2_000_000L, h.debts.debts().single().paidAmountRials)
        assertTrue(h.transactions.getAll().isEmpty())
    }

    @Test
    fun `the expense is rolled back when updating the debt fails`() = runTest {
        val h = build(listOf(debt(id = 1L, total = 10_000_000L, paid = 2_000_000L)))
        h.viewModel.uiState.first { it.rows.isNotEmpty() }
        h.debts.failNextPayment = true

        val event = async(start = CoroutineStart.UNDISPATCHED) { h.viewModel.events.first() }
        h.viewModel.addPayment(1L, 1_000_000L, fromAccountId = 1L)

        assertEquals("ثبت پرداخت انجام نشد.", event.await())
        assertEquals(2_000_000L, h.debts.debts().single().paidAmountRials)
        assertTrue(h.transactions.getAll().isEmpty())
    }

    @Test
    fun `deleting removes the debt`() = runTest {
        val h = build(
            listOf(
                debt(id = 1L, title = "اول"),
                debt(id = 2L, title = "دوم"),
            ),
        )
        h.viewModel.uiState.first { it.rows.size == 2 }

        h.viewModel.deleteDebt(1L)

        val state = h.viewModel.uiState.first { it.rows.size == 1 }
        assertEquals("دوم", state.rows.single().title)
        assertEquals(1, h.debts.debts().size)
    }

    @Test
    fun `rows are ordered overdue first, then upcoming, continuous, and settled last`() = runTest {
        val h = build(
            listOf(
                debt(
                    id = 1L,
                    title = "تسویه‌شده",
                    total = 1_000_000L,
                    paid = 1_000_000L,
                    dueDate = today.plusDays(1),
                ),
                debt(id = 2L, title = "مستمر", kind = DebtKind.PERSONAL, accountId = null, isContinuous = true, dueDate = null),
                debt(id = 3L, title = "بعدی", dueDate = today.plusDays(10)),
                debt(id = 4L, title = "معوق", dueDate = today.plusDays(-2)),
                debt(id = 5L, title = "نزدیک", dueDate = today.plusDays(2)),
            ),
        )
        val state = h.viewModel.uiState.first { !it.isLoading }

        assertEquals(listOf("معوق", "نزدیک", "بعدی", "مستمر", "تسویه‌شده"), state.rows.map { it.title })
        assertTrue(state.rows.first().isOverdue)
        assertTrue(state.rows.last().isSettled)
        assertEquals(1, state.summary.overdueCount)
        assertEquals(4, state.summary.activeCount)
    }

    @Test
    fun `unit and privacy preference are exposed in the state`() = runTest {
        val h = build(
            preferences = FakePreferencesRepository(
                initialUnit = AmountUnit.RIAL,
                privacyOn = true,
            ),
        )
        val state = h.viewModel.uiState.first { !it.isLoading }

        assertEquals(AmountUnit.RIAL, state.amountUnit)
        assertTrue(state.privacyMode)
    }
}
