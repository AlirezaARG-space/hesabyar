package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Default Persian category tree, inserted only when the table is empty.
 * Icons are referenced by stable names mapped to Material icons in the UI layer.
 *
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
