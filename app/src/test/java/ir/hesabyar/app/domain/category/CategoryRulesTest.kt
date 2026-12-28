package ir.hesabyar.app.domain.category

import ir.hesabyar.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryRulesTest {

    @Test
    fun `expense sms keywords map to the new default categories`() {
        assertEquals(
            "خرید اینترنتی",
            CategoryRules.suggestCategoryName("خرید اینترنتی: 1,500,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "کارت به کارت",
            CategoryRules.suggestCategoryName("انتقال کارت‌به‌کارت 2,000,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "شارژ و اینترنت",
            CategoryRules.suggestCategoryName("خرید شارژ 500,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "قسط و وام",
            CategoryRules.suggestCategoryName("پرداخت قسط وام 3,000,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "بیمه",
            CategoryRules.suggestCategoryName("پرداخت بیمه شخص ثالث 4,000,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "خوراک",
            CategoryRules.suggestCategoryName("خرید از رستوران 800,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "حمل‌ونقل",
            CategoryRules.suggestCategoryName("تاکسی اینترنتی 150,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "اجاره و شارژ ساختمان",
            CategoryRules.suggestCategoryName("پرداخت شارژ ساختمان 1,000,000 ریال", TransactionType.EXPENSE),
        )
    }

    @Test
    fun `online shopping wins over charging and generic shopping`() {
        assertEquals(
            "خرید اینترنتی",
            CategoryRules.suggestCategoryName("خرید اینترنتی از فروشگاه 900,000 ریال", TransactionType.EXPENSE),
        )
        assertEquals(
            "شارژ و اینترنت",
            CategoryRules.suggestCategoryName("خرید بسته اینترنت همراه 200,000 ریال", TransactionType.EXPENSE),
        )
    }

    @Test
    fun `income sms keywords map to income defaults`() {
        assertEquals(
            "یارانه",
            CategoryRules.suggestCategoryName("واریز یارانه 400,000 ریال", TransactionType.INCOME),
        )
        assertEquals(
            "بازگشت وجه",
            CategoryRules.suggestCategoryName("بازگشت وجه خرید 1,200,000 ریال", TransactionType.INCOME),
        )
        assertEquals(
            "کارت به کارت",
            CategoryRules.suggestCategoryName("واریز کارت به کارت 5,000,000 ریال", TransactionType.INCOME),
        )
        assertEquals(
            "پروژه و فریلنسری",
            CategoryRules.suggestCategoryName("واریز قرارداد پروژه 8,000,000 ریال", TransactionType.INCOME),
        )
        assertEquals(
            "حقوق",
            CategoryRules.suggestCategoryName("واریز حقوق ماهانه 20,000,000 ریال", TransactionType.INCOME),
        )
    }

    @Test
    fun `rules do not cross transaction types and internal transfers get no suggestion`() {
        assertNull(CategoryRules.suggestCategoryName("یارانه 400,000 ریال", TransactionType.EXPENSE))
        assertNull(CategoryRules.suggestCategoryName("خرید اینترنتی", TransactionType.INCOME))
        assertNull(CategoryRules.suggestCategoryName("خرید اینترنتی", TransactionType.INTERNAL_TRANSFER))
        assertNull(CategoryRules.suggestCategoryName("", TransactionType.EXPENSE))
    }

    @Test
    fun `search ignores ZWNJ spaces Arabic letters and Persian digits`() {
        assertTrue(CategoryRules.matchesQuery("حمل‌ونقل", "حمل ونقل"))
        assertTrue(CategoryRules.matchesQuery("حمل‌ونقل", "حملونقل"))
        assertTrue(CategoryRules.matchesQuery("خرید اینترنتی", "خریداینترنتی"))
        assertTrue(CategoryRules.matchesQuery("پس‌انداز", "پس انداز"))
        assertTrue(CategoryRules.matchesQuery("قسط و وام", ""))
        assertFalse(CategoryRules.matchesQuery("خوراک", "سفر"))
    }

    @Test
    fun `custom category icons are chosen from the name and type`() {
        assertEquals("shopping_cart", CategoryRules.suggestIconName("خرید اینترنتی", TransactionType.EXPENSE))
        assertEquals("restaurant", CategoryRules.suggestIconName("کافه و صبحانه", TransactionType.EXPENSE))
        assertEquals("checkroom", CategoryRules.suggestIconName("پوشاک", TransactionType.EXPENSE))
        assertEquals("pets", CategoryRules.suggestIconName("حیوانات خانگی", TransactionType.EXPENSE))
        assertEquals("account_balance", CategoryRules.suggestIconName("قسط مسکن", TransactionType.EXPENSE))
        assertEquals("swap_horiz", CategoryRules.suggestIconName("کارت به کارت", TransactionType.EXPENSE))
        assertEquals("payments", CategoryRules.suggestIconName("درآمد متفرقه", TransactionType.INCOME))
        assertEquals("work", CategoryRules.suggestIconName("پروژه جدید", TransactionType.EXPENSE))
    }
}
