package ir.hesabyar.app.presentation.transactions

import androidx.lifecycle.SavedStateHandle
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.DebtLinkResult
import ir.hesabyar.app.domain.usecase.UpdateTransactionUseCase
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeCategoryRepository
import ir.hesabyar.app.testutil.FakeDebtLinkRepository
import ir.hesabyar.app.testutil.FakeDebtRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionDetailViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class Harness(
        val viewModel: TransactionDetailViewModel,
        val links: FakeDebtLinkRepository,
    )

    private fun debt(
        id: Long,
        total: Long = 10_000_000L,
        paid: Long = 0L,
        accountId: Long? = 1L,
    ) = Debt(
        id = id,
        title = "بدهی $id",
        kind = DebtKind.BANK,
        accountId = accountId,
        totalAmountRials = total,
        paidAmountRials = paid,
        autoLinkSms = true,
    )

    private suspend fun build(
        transaction: Transaction = Transaction(
            id = 20L,
            accountId = 1L,
            type = TransactionType.EXPENSE,
            amountRials = 1_000_000L,
            timestamp = 1_700_000_000_000L,
        ),
        debts: List<Debt> = listOf(debt(1L), debt(2L)),
        accountList: List<Account> = listOf(
            Account(
                id = 1L,
                bankName = "بانک ملی ایران",
                cardNumber = "6037990000001234",
                balanceRials = 5_000_000L,
                colorHex = "#123456",
            ),
        ),
        categoryList: List<Category> = emptyList(),
        openCategoryPickerOnLoad: Boolean = false,
    ): Harness {
        val transactions = FakeTransactionRepository()
        transactions.add(transaction)
        val accounts = FakeAccountRepository(accountList)
        val categories = FakeCategoryRepository(categoryList)
        val links = FakeDebtLinkRepository()
        val savedState = mutableMapOf<String, Any>(
            TransactionDetailViewModel.ARG_TRANSACTION_ID to transaction.id,
        )
        if (openCategoryPickerOnLoad) {
            savedState[TransactionDetailViewModel.ARG_OPEN_CATEGORY_PICKER] = true
        }
        val viewModel = TransactionDetailViewModel(
            savedStateHandle = SavedStateHandle(savedState),
            transactionRepository = transactions,
            accountRepository = accounts,
            categoryRepository = categories,
            preferencesRepository = FakePreferencesRepository(),
            updateTransaction = UpdateTransactionUseCase(transactions, accounts, categories),
            debtRepository = FakeDebtRepository(debts),
            debtLinkRepository = links,
        )
        return Harness(viewModel, links)
    }

    @Test
    fun `expense is exposed with active debts before settled ones`() = runTest {
        val h = build(
            debts = listOf(
                debt(1L, total = 5_000_000L, paid = 5_000_000L),
                debt(2L, total = 10_000_000L),
                debt(3L, total = 8_000_000L, paid = 2_000_000L),
            ),
        )

        val state = h.viewModel.uiState.first { it.transaction != null && it.debts.size == 3 }

        assertEquals(20L, state.transaction?.id)
        assertEquals(listOf(2L, 3L, 1L), state.debts.map { it.id })
        assertNull(state.linkedDebt)
    }

    @Test
    fun `linked debt is resolved from the transaction link`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 1_000_000L,
                timestamp = 1_700_000_000_000L,
                debtId = 2L,
                debtAppliedRials = 750_000L,
            ),
        )

        val state = h.viewModel.uiState.first { it.transaction != null && it.debts.size == 2 }

        assertEquals(2L, state.linkedDebt?.id)
        assertEquals(750_000L, state.transaction?.debtAppliedRials)
    }

    @Test
    fun `linking an unlinked expense calls the repository and confirms`() = runTest {
        val h = build()
        h.viewModel.uiState.first { it.transaction != null && it.debts.size == 2 }
        h.links.linkResult = DebtLinkResult.Linked(debtId = 2L, appliedRials = 1_000_000L)

        h.viewModel.linkDebt(2L)

        val state = h.viewModel.uiState.first { it.linkMessage != null }
        assertEquals(listOf(20L to 2L), h.links.linkCalls)
        assertEquals(emptyList<Long>(), h.links.unlinkCalls)
        assertEquals("این تراکنش به بدهی وصل شد.", state.linkMessage)
    }

    @Test
    fun `link failure surfaces the repository message`() = runTest {
        val h = build()
        h.viewModel.uiState.first { it.transaction != null && it.debts.size == 2 }
        h.links.linkResult = DebtLinkResult.Failed("این بدهی تسویه شده است.")

        h.viewModel.linkDebt(1L)

        val state = h.viewModel.uiState.first { it.linkMessage != null }
        assertEquals("این بدهی تسویه شده است.", state.linkMessage)
    }

    @Test
    fun `changing the linked debt releases the old one first`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 1_000_000L,
                timestamp = 1_700_000_000_000L,
                debtId = 1L,
                debtAppliedRials = 1_000_000L,
            ),
        )
        h.viewModel.uiState.first { it.transaction != null && it.debts.size == 2 }
        h.links.unlinkResult = DebtLinkResult.Unlinked(debtId = 1L, releasedRials = 1_000_000L)
        h.links.linkResult = DebtLinkResult.Linked(debtId = 2L, appliedRials = 1_000_000L)

        h.viewModel.linkDebt(2L)

        val state = h.viewModel.uiState.first { it.linkMessage != null }
        assertEquals(listOf(20L), h.links.unlinkCalls)
        assertEquals(listOf(20L to 2L), h.links.linkCalls)
        assertEquals("این تراکنش به بدهی وصل شد.", state.linkMessage)
    }

    @Test
    fun `a failed release keeps the old link and does not link the new debt`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 1_000_000L,
                timestamp = 1_700_000_000_000L,
                debtId = 1L,
                debtAppliedRials = 1_000_000L,
            ),
        )
        h.viewModel.uiState.first { it.transaction != null && it.debts.size == 2 }
        h.links.unlinkResult = DebtLinkResult.Failed("تراکنش پیدا نشد.")

        h.viewModel.linkDebt(2L)

        val state = h.viewModel.uiState.first { it.linkMessage != null }
        assertEquals(listOf(20L), h.links.unlinkCalls)
        assertEquals(emptyList<Pair<Long, Long>>(), h.links.linkCalls)
        assertEquals("تراکنش پیدا نشد.", state.linkMessage)
    }

    @Test
    fun `unlink shows confirmation, failure message and can be cleared`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 1_000_000L,
                timestamp = 1_700_000_000_000L,
                debtId = 1L,
                debtAppliedRials = 1_000_000L,
            ),
        )
        h.viewModel.uiState.first { it.transaction != null && it.debts.size == 2 }

        h.links.unlinkResult = DebtLinkResult.Unlinked(debtId = 1L, releasedRials = 1_000_000L)
        h.viewModel.unlinkDebt()
        var state = h.viewModel.uiState.first { it.linkMessage != null }
        assertEquals("ارتباط این تراکنش با بدهی حذف شد.", state.linkMessage)
        assertEquals(listOf(20L), h.links.unlinkCalls)

        h.viewModel.clearLinkMessage()
        state = h.viewModel.uiState.first { it.linkMessage == null }
        assertNull(state.linkMessage)

        h.links.unlinkResult = DebtLinkResult.Failed("این تراکنش به بدهی‌ای وصل نیست.")
        h.viewModel.unlinkDebt()
        state = h.viewModel.uiState.first { it.linkMessage != null }
        assertEquals("این تراکنش به بدهی‌ای وصل نیست.", state.linkMessage)
    }

    @Test
    fun `deleting an income that would overdraw a non-current account is refused`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.INCOME,
                amountRials = 2_000_000L,
                timestamp = 1_700_000_000_000L,
            ),
            accountList = listOf(
                Account(
                    id = 1L,
                    bankName = "بانک ملی ایران",
                    cardNumber = "6037990000001234",
                    balanceRials = 1_000_000L,
                    colorHex = "#123456",
                    accountType = AccountType.SHORT_TERM,
                ),
            ),
        )
        h.viewModel.uiState.first { it.transaction != null }

        h.viewModel.delete()

        val state = h.viewModel.uiState.first { it.error != null }
        assertTrue(state.error!!.contains("حذف این تراکنش ممکن نیست"))
        assertFalse(state.deleted)
    }

    @Test
    fun `deleting an income within the overdraft ceiling is allowed`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.INCOME,
                amountRials = 2_000_000L,
                timestamp = 1_700_000_000_000L,
            ),
            accountList = listOf(
                Account(
                    id = 1L,
                    bankName = "بانک ملی ایران",
                    cardNumber = "6037990000001234",
                    balanceRials = 1_000_000L,
                    colorHex = "#123456",
                    accountType = AccountType.CURRENT,
                    overdraftLimitRials = 2_000_000L,
                ),
            ),
        )
        h.viewModel.uiState.first { it.transaction != null }

        h.viewModel.delete()

        val state = h.viewModel.uiState.first { it.deleted }
        assertTrue(state.deleted)
        assertNull(state.error)
    }

    @Test
    fun `choosing a category on detail saves it immediately`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(categoryList = listOf(food))
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }

        h.viewModel.setCategory(10L)

        val state = h.viewModel.uiState.first { it.categoryMessage != null }
        assertEquals(10L, state.transaction?.categoryId)
        assertEquals("ثبت شد", state.categoryMessage)
        assertFalse(state.isCategoryPickerOpen)
        assertNull(state.categoryError)
        assertNull(state.error)
    }

    @Test
    fun `choosing a category of the wrong type is ignored`() = runTest {
        val salary = Category(id = 11L, name = "حقوق", iconName = "work", type = TransactionType.INCOME)
        val h = build(categoryList = listOf(salary))
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }

        h.viewModel.setCategory(11L)

        val state = h.viewModel.uiState.value
        assertNull(state.transaction?.categoryId)
        assertNull(state.categoryMessage)
    }

    @Test
    fun `a quick category can be replaced with another matching category`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val taxi = Category(id = 12L, name = "حمل‌ونقل", iconName = "directions_car", type = TransactionType.EXPENSE)
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 1_000_000L,
                timestamp = 1_700_000_000_000L,
                categoryId = 10L,
                description = "یادداشت قبلی",
            ),
            categoryList = listOf(food, taxi),
        )
        h.viewModel.uiState.first { it.transaction != null && it.categories.size == 2 }

        h.viewModel.setCategory(12L)

        val state = h.viewModel.uiState.first { it.categoryMessage != null }
        assertEquals(12L, state.transaction?.categoryId)
        assertEquals("ثبت شد", state.categoryMessage)
        assertEquals("یادداشت قبلی", state.transaction?.description)
        assertEquals(1_000_000L, state.transaction?.amountRials)
    }

    @Test
    fun `opening and dismissing the category picker toggles the sheet state`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(categoryList = listOf(food))
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }

        h.viewModel.openCategoryPicker()
        var state = h.viewModel.uiState.first { it.isCategoryPickerOpen }
        assertNull(state.categoryError)

        h.viewModel.dismissCategoryPicker()
        state = h.viewModel.uiState.first { !it.isCategoryPickerOpen }
        assertNull(state.categoryError)
    }

    @Test
    fun `notification route auto-opens the picker for an uncategorized transaction`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(categoryList = listOf(food), openCategoryPickerOnLoad = true)

        val state = h.viewModel.uiState.first { it.transaction != null && it.isCategoryPickerOpen }
        assertEquals(TransactionType.EXPENSE, state.transaction?.type)
        assertNull(state.transaction?.categoryId)
    }

    @Test
    fun `notification route does not open the picker for an internal transfer`() = runTest {
        val h = build(
            transaction = Transaction(
                id = 20L,
                accountId = 1L,
                targetAccountId = 1L,
                type = TransactionType.INTERNAL_TRANSFER,
                amountRials = 1_000_000L,
                timestamp = 1_700_000_000_000L,
            ),
            openCategoryPickerOnLoad = true,
        )

        val state = h.viewModel.uiState.first { it.transaction != null }
        assertFalse(state.isCategoryPickerOpen)
        h.viewModel.openCategoryPicker()
        assertFalse(h.viewModel.uiState.value.isCategoryPickerOpen)
    }

    @Test
    fun `a failed category save keeps the picker open with the error`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(
            categoryList = listOf(food),
            accountList = listOf(
                Account(
                    id = 1L,
                    bankName = "بانک ملی ایران",
                    cardNumber = "6037990000001234",
                    balanceRials = 5_000_000L,
                    colorHex = "#123456",
                    isActive = false,
                ),
            ),
        )
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }
        h.viewModel.openCategoryPicker()
        h.viewModel.uiState.first { it.isCategoryPickerOpen }

        h.viewModel.setCategory(10L)

        val state = h.viewModel.uiState.first { it.categoryError != null }
        assertTrue(state.isCategoryPickerOpen)
        assertNull(state.categoryMessage)
        assertNull(state.transaction?.categoryId)
        assertTrue(state.categoryError!!.isNotBlank())
    }

    @Test
    fun `custom category is created with an automatic icon and saved immediately`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(categoryList = listOf(food))
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }
        h.viewModel.openCategoryPicker()
        h.viewModel.uiState.first { it.isCategoryPickerOpen }

        h.viewModel.createCategoryAndSelect("خرید اینترنتی")

        val state = h.viewModel.uiState.first { it.categoryMessage != null }
        val created = state.categories.firstOrNull { it.name == "خرید اینترنتی" }
        assertTrue(created != null)
        assertEquals("shopping_cart", created!!.iconName)
        assertEquals(TransactionType.EXPENSE, created.type)
        assertEquals(created.id, state.transaction?.categoryId)
        assertEquals("ثبت شد", state.categoryMessage)
        assertFalse(state.isCategoryPickerOpen)
        assertNull(state.categoryError)
    }

    @Test
    fun `duplicate custom category name is rejected and the picker stays open`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(categoryList = listOf(food))
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }
        h.viewModel.openCategoryPicker()
        h.viewModel.uiState.first { it.isCategoryPickerOpen }

        h.viewModel.createCategoryAndSelect("خوراک")

        val state = h.viewModel.uiState.first { it.categoryError != null }
        assertEquals("این دسته‌بندی از قبل وجود دارد.", state.categoryError)
        assertTrue(state.isCategoryPickerOpen)
        assertEquals(1, state.categories.size)
        assertNull(state.categoryMessage)
        assertNull(state.transaction?.categoryId)
    }

    @Test
    fun `blank custom category name is rejected without inserting`() = runTest {
        val food = Category(id = 10L, name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE)
        val h = build(categoryList = listOf(food))
        h.viewModel.uiState.first { it.transaction != null && it.categories.isNotEmpty() }
        h.viewModel.openCategoryPicker()
        h.viewModel.uiState.first { it.isCategoryPickerOpen }

        h.viewModel.createCategoryAndSelect("   ")

        val state = h.viewModel.uiState.first { it.categoryError != null }
        assertEquals("نام دسته‌بندی را وارد کنید.", state.categoryError)
        assertEquals(1, state.categories.size)
        assertTrue(state.isCategoryPickerOpen)
    }
}
