package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    fun observeByType(type: TransactionType): Flow<List<Category>>
    fun observeArchived(): Flow<List<Category>>
    suspend fun getById(id: Long): Category?
    suspend fun count(): Int
    suspend fun insert(category: Category): Long
    suspend fun insertAll(categories: List<Category>)
    suspend fun archive(categoryId: Long)
    suspend fun restore(categoryId: Long)
}
