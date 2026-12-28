package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.CategoryDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao,
) : CategoryRepository {

    override fun observeAll(): Flow<List<Category>> =
        categoryDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        categoryDao.observeByType(type).map { entities -> entities.map { it.toDomain() } }

    override fun observeArchived(): Flow<List<Category>> =
        categoryDao.observeArchived().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Long): Category? = categoryDao.getById(id)?.toDomain()

    override suspend fun count(): Int = categoryDao.count()

    override suspend fun insert(category: Category): Long =
        categoryDao.insert(category.copy(id = 0L).toEntity())

    override suspend fun insertAll(categories: List<Category>) {
        categoryDao.insertAll(categories.map { it.copy(id = 0L).toEntity() })
    }

    override suspend fun archive(categoryId: Long) {
        categoryDao.setArchived(categoryId, true)
    }

    override suspend fun restore(categoryId: Long) {
        categoryDao.setArchived(categoryId, false)
    }
}
