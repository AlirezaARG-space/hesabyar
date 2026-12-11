package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Default Persian category tree, inserted only when the table is empty.
 * Icons are referenced by stable names mapped to Material icons in the UI layer.
 *
 * Expense categories ship with a sensible 50/30/20 bucket. «سایر» intentionally stays
 * unmapped so its spending is reported as unclassified instead of being guessed.
 */
object DefaultCategories {
    val all: List<Category> = listOf(
        Category(
            name = "خوراک",
            iconName = "restaurant",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.NEEDS,
        ),
        Category(
            name = "حمل‌ونقل",
            iconName = "directions_car",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.NEEDS,
        ),
        Category(
            name = "قبوض",
            iconName = "receipt_long",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.NEEDS,
        ),
        Category(
            name = "خرید",
            iconName = "shopping_bag",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.WANTS,
        ),
        Category(
            name = "سلامت",
            iconName = "local_hospital",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.NEEDS,
        ),
        Category(
            name = "سرگرمی",
            iconName = "sports_esports",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.WANTS,
        ),
        Category(
            name = "آموزش",
            iconName = "school",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.NEEDS,
        ),
        Category(
            name = "سفر",
            iconName = "flight",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.WANTS,
        ),
        Category(
            name = "هدیه",
            iconName = "card_giftcard",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.WANTS,
        ),
        Category(name = "سایر", iconName = "more_horiz", type = TransactionType.EXPENSE),
        Category(
            name = "پس‌انداز",
            iconName = "savings",
            type = TransactionType.EXPENSE,
            spendingBucket = SpendingBucket.SAVINGS,
        ),
        Category(name = "حقوق", iconName = "work", type = TransactionType.INCOME),
        Category(name = "سود بانکی", iconName = "savings", type = TransactionType.INCOME),
        Category(name = "هدیه", iconName = "card_giftcard", type = TransactionType.INCOME),
        Category(name = "فروش", iconName = "sell", type = TransactionType.INCOME),
        Category(name = "سایر", iconName = "more_horiz", type = TransactionType.INCOME),
    )
}

@Singleton
class SeedDefaultCategoriesUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke() {
        if (categoryRepository.count() == 0) {
            categoryRepository.insertAll(DefaultCategories.all)
        }
    }
}
