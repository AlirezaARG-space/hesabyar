package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Default Persian category tree.
 *
 * The original sixteen entries keep their positions so fresh installs get the same ids that
 * older databases already have. New defaults are appended at the end; seeding uses
 * insert-ignore on the unique (name, type) index, so upgrades add only the missing defaults
 * without duplicating or overwriting categories the user already has.
 *
 * Icons are referenced by stable names mapped to Material icons in the UI layer.
 * «پس‌انداز» stays in the expense list even though the 50/30/20 screen no longer reads categories:
 * it is a useful bucket for transactions the user wants to record as savings.
 */
object DefaultCategories {
    val all: List<Category> = listOf(
        Category(name = "خوراک", iconName = "restaurant", type = TransactionType.EXPENSE),
        Category(name = "حمل‌ونقل", iconName = "directions_car", type = TransactionType.EXPENSE),
        Category(name = "قبوض", iconName = "receipt_long", type = TransactionType.EXPENSE),
        Category(name = "خرید", iconName = "shopping_bag", type = TransactionType.EXPENSE),
        Category(name = "سلامت", iconName = "local_hospital", type = TransactionType.EXPENSE),
        Category(name = "سرگرمی", iconName = "sports_esports", type = TransactionType.EXPENSE),
        Category(name = "آموزش", iconName = "school", type = TransactionType.EXPENSE),
        Category(name = "سفر", iconName = "flight", type = TransactionType.EXPENSE),
        Category(name = "هدیه", iconName = "card_giftcard", type = TransactionType.EXPENSE),
        Category(name = "سایر", iconName = "more_horiz", type = TransactionType.EXPENSE),
        Category(name = "پس‌انداز", iconName = "savings", type = TransactionType.EXPENSE),
        Category(name = "حقوق", iconName = "work", type = TransactionType.INCOME),
        Category(name = "سود بانکی", iconName = "savings", type = TransactionType.INCOME),
        Category(name = "هدیه", iconName = "card_giftcard", type = TransactionType.INCOME),
        Category(name = "فروش", iconName = "sell", type = TransactionType.INCOME),
        Category(name = "سایر", iconName = "more_horiz", type = TransactionType.INCOME),
        // Added in 1.13.0. Appended after the original set so existing ids stay stable.
        Category(name = "خرید اینترنتی", iconName = "shopping_cart", type = TransactionType.EXPENSE),
        Category(name = "کارت به کارت", iconName = "swap_horiz", type = TransactionType.EXPENSE),
        Category(name = "شارژ و اینترنت", iconName = "phone_android", type = TransactionType.EXPENSE),
        Category(name = "قسط و وام", iconName = "account_balance", type = TransactionType.EXPENSE),
        Category(name = "بیمه", iconName = "health_and_safety", type = TransactionType.EXPENSE),
        Category(name = "اجاره و شارژ ساختمان", iconName = "home", type = TransactionType.EXPENSE),
        Category(name = "پوشاک", iconName = "checkroom", type = TransactionType.EXPENSE),
        Category(name = "حیوانات خانگی", iconName = "pets", type = TransactionType.EXPENSE),
        Category(name = "خیریه", iconName = "volunteer_activism", type = TransactionType.EXPENSE),
        Category(name = "کارت به کارت", iconName = "swap_horiz", type = TransactionType.INCOME),
        Category(name = "یارانه", iconName = "payments", type = TransactionType.INCOME),
        Category(name = "بازگشت وجه", iconName = "payments", type = TransactionType.INCOME),
        Category(name = "پروژه و فریلنسری", iconName = "work", type = TransactionType.INCOME),
    )
}

@Singleton
class SeedDefaultCategoriesUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
) {
    /**
     * Idempotent: only defaults whose (name, type) is not present yet are inserted, so existing
     * installs receive new defaults once without duplicates, overwriting user categories or
     * wasting autoincrement ids on ignored inserts.
     */
    suspend operator fun invoke() {
        val existing = categoryRepository.getAll()
            .map { category -> category.name.trim() to category.type }
            .toSet()
        val missing = DefaultCategories.all.filterNot { category ->
            (category.name.trim() to category.type) in existing
        }
        if (missing.isNotEmpty()) {
            categoryRepository.insertAll(missing)
        }
    }
}
