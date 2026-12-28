package ir.hesabyar.app.domain.category

import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.sms.SmsTextNormalizer

/**
 * Pure category helpers shared by SMS ingest, the category picker and custom-category creation.
 *
 * SMS suggestions are computed in memory from the message body and only the resulting category
 * id is stored on the transaction; the raw SMS is never persisted or logged.
 */
object CategoryRules {

    private data class SmsRule(val categoryName: String, val keywords: List<String>)

    // Specific phrases come before shorter ones (for example "شارژ ساختمان" before "شارژ",
    // and "خرید اینترنتی" before any generic shopping wording).
    private val expenseRules = listOf(
        SmsRule(
            "اجاره و شارژ ساختمان",
            listOf("اجاره", "شارژ ساختمان", "شارژساختمان"),
        ),
        SmsRule(
            "شارژ و اینترنت",
            listOf("شارژ", "بسته اینترنت", "بسته اینترنتی", "اینترنت همراه", "ترافیک"),
        ),
        SmsRule(
            "خرید اینترنتی",
            listOf(
                "خرید اینترنتی",
                "خریداینترنتی",
                "پرداخت اینترنتی",
                "پرداختاینترنتی",
                "درگاه اینترنتی",
                "فروشگاه اینترنتی",
            ),
        ),
        SmsRule(
            "کارت به کارت",
            listOf("کارت به کارت", "کارتبهکارت", "انتقال کارت به کارت"),
        ),
        SmsRule("بیمه", listOf("بیمه")),
        SmsRule("قسط و وام", listOf("قسط", "اقساط", "وام", "تسهیلات")),
        SmsRule(
            "خوراک",
            listOf("رستوران", "کافه", "فست فود", "فستفود", "اغذیه", "قهوه", "کافی شاپ"),
        ),
        SmsRule(
            "حمل‌ونقل",
            listOf("تاکسی", "اسنپ", "تپسی", "مترو", "بنزین", "اتوبوس", "قطار", "حمل و نقل", "حملونقل"),
        ),
        SmsRule(
            "قبوض",
            listOf("قبض", "قبض برق", "قبض گاز", "قبض آب", "تلفن ثابت"),
        ),
        SmsRule(
            "سلامت",
            listOf("داروخانه", "بیمارستان", "درمان", "پزشک", "دارو"),
        ),
        SmsRule("پوشاک", listOf("پوشاک", "لباس", "کفش")),
        SmsRule("پس‌انداز", listOf("پس انداز", "پسانداز")),
    )

    private val incomeRules = listOf(
        SmsRule("یارانه", listOf("یارانه")),
        SmsRule(
            "بازگشت وجه",
            listOf("بازگشت وجه", "برگشت وجه", "عودت", "استرداد", "بازپرداخت"),
        ),
        SmsRule("کارت به کارت", listOf("کارت به کارت", "کارتبهکارت")),
        SmsRule(
            "پروژه و فریلنسری",
            listOf("فریلنس", "پروژه", "قرارداد"),
        ),
        SmsRule("حقوق", listOf("حقوق")),
        SmsRule("سود بانکی", listOf("سود")),
    )

    /**
     * Returns the default category name that best matches the SMS wording, or null when no
     * rule applies. The caller still requires the user to tap the suggested category.
     */
    fun suggestCategoryName(rawSmsBody: String, type: TransactionType): String? {
        if (type == TransactionType.INTERNAL_TRANSFER) return null
        val text = SmsTextNormalizer.normalize(rawSmsBody)
        if (text.isBlank()) return null
        val rules = when (type) {
            TransactionType.EXPENSE -> expenseRules
            TransactionType.INCOME -> incomeRules
            TransactionType.INTERNAL_TRANSFER -> emptyList()
        }
        return rules.firstOrNull { rule ->
            rule.keywords.any { keyword -> text.contains(keyword) }
        }?.categoryName
    }

    /** Picks a fitting local icon name for a newly created custom category. */
    fun suggestIconName(name: String, type: TransactionType): String {
        val text = SmsTextNormalizer.normalize(name)
        return when {
            text.containsAny("خرید اینترنتی", "خریداینترنتی") -> "shopping_cart"
            text.containsAny("خوراک", "رستوران", "کافه", "فستفود", "غذا") -> "restaurant"
            text.containsAny("حمل", "خودرو", "ماشین", "بنزین", "تاکسی", "سفر") -> "directions_car"
            text.containsAny("قبض", "برق", "آب", "گاز") -> "receipt_long"
            text.containsAny("اینترنت", "شارژ", "موبایل", "تلفن") -> "phone_android"
            text.containsAny("خرید", "فروشگاه", "بازار") -> "shopping_bag"
            text.containsAny("پوشاک", "لباس", "کفش") -> "checkroom"
            text.containsAny("سلامت", "دارو", "پزشک", "بیمار", "درمان") -> "local_hospital"
            text.containsAny("بیمه") -> "health_and_safety"
            text.containsAny("قسط", "وام", "بانک", "تسهیلات") -> "account_balance"
            text.containsAny("اجاره", "خانه", "مسکن", "ساختمان") -> "home"
            text.containsAny("حیوان", "پت") -> "pets"
            text.containsAny("خیریه", "کمک", "صدقه") -> "volunteer_activism"
            text.containsAny("پسانداز", "پس انداز", "قلک") -> "savings"
            text.containsAny("آموزش", "کلاس", "کتاب", "مدرسه", "دانشگاه") -> "school"
            text.containsAny("بازی", "سرگرمی", "فیلم", "سینما") -> "sports_esports"
            text.containsAny("هدیه", "کادو") -> "card_giftcard"
            text.containsAny("کارت به کارت", "کارتبهکارت", "انتقال") -> "swap_horiz"
            text.containsAny("یارانه", "بازگشت", "برگشت", "حقوق", "درآمد") -> "payments"
            text.containsAny("پروژه", "فریلنس", "کار") -> "work"
            else -> when (type) {
                TransactionType.INCOME -> "payments"
                TransactionType.INTERNAL_TRANSFER -> "swap_horiz"
                TransactionType.EXPENSE -> "shopping_bag"
            }
        }
    }

    /**
     * Case/space/ZWNJ-tolerant search for the category picker. Persian and Arabic forms of
     * yeh/kaf and Persian digits are normalised first.
     */
    fun matchesQuery(name: String, query: String): Boolean {
        val needle = compact(query)
        if (needle.isEmpty()) return true
        return compact(name).contains(needle)
    }

    private fun compact(value: String): String =
        SmsTextNormalizer.normalize(value).replace(" ", "")

    private fun String.containsAny(vararg words: String): Boolean = words.any { contains(it) }
}
