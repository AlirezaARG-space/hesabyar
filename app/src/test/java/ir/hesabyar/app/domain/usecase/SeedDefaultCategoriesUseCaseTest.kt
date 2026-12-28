package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeCategoryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDefaultCategoriesUseCaseTest {

    @Test
    fun `default list keeps خرید and adds the new categories once`() = runTest {
        val repository = FakeCategoryRepository()
        val seed = SeedDefaultCategoriesUseCase(repository)

        seed()
        val first = repository.getByType(TransactionType.EXPENSE) +
            repository.getByType(TransactionType.INCOME)
        seed()
        val second = repository.getByType(TransactionType.EXPENSE) +
            repository.getByType(TransactionType.INCOME)

        assertEquals(DefaultCategories.all.size, first.size)
        assertEquals(first, second)
        assertTrue(first.any { it.name == "خرید" && it.type == TransactionType.EXPENSE })
        assertFalse(first.any { it.name == "خرید حضوری" })
        val names = listOf(
            "خرید اینترنتی" to TransactionType.EXPENSE,
            "کارت به کارت" to TransactionType.EXPENSE,
            "شارژ و اینترنت" to TransactionType.EXPENSE,
            "قسط و وام" to TransactionType.EXPENSE,
            "بیمه" to TransactionType.EXPENSE,
            "اجاره و شارژ ساختمان" to TransactionType.EXPENSE,
            "پوشاک" to TransactionType.EXPENSE,
            "حیوانات خانگی" to TransactionType.EXPENSE,
            "خیریه" to TransactionType.EXPENSE,
            "کارت به کارت" to TransactionType.INCOME,
            "یارانه" to TransactionType.INCOME,
            "بازگشت وجه" to TransactionType.INCOME,
            "پروژه و فریلنسری" to TransactionType.INCOME,
        )
        names.forEach { (name, type) ->
            assertTrue("missing $name/$type", first.any { it.name == name && it.type == type })
        }
        assertEquals(first.size, first.map { it.name to it.type }.distinct().size)
    }

    @Test
    fun `seeding an existing install adds only missing defaults without overwriting`() = runTest {
        val existingFood = Category(
            id = 1L,
            name = "خوراک",
            iconName = "fastfood",
            type = TransactionType.EXPENSE,
        )
        val custom = Category(
            id = 2L,
            name = "کلاس زبان",
            iconName = "school",
            type = TransactionType.EXPENSE,
        )
        val repository = FakeCategoryRepository(listOf(existingFood, custom))
        val seed = SeedDefaultCategoriesUseCase(repository)

        seed()

        val all = repository.getByType(TransactionType.EXPENSE) +
            repository.getByType(TransactionType.INCOME)
        val food = all.single { it.id == 1L }
        assertEquals("fastfood", food.iconName)
        assertTrue(all.any { it.id == 2L && it.name == "کلاس زبان" })
        assertEquals(DefaultCategories.all.size + 1, all.size)
        assertEquals(1, all.count { it.name == "خوراک" && it.type == TransactionType.EXPENSE })
    }
}
