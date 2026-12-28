package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    fun observeByType(type: TransactionType): Flow<List<Category>>
    suspend fun getAll(): List<Category>
    suspend fun getById(id: Long): Category?
    suspend fun getByType(type: TransactionType): List<Category>
    suspend fun count(): Int

    /** Inserts one custom category and returns its new id, or -1 when (name, type) exists. */
    suspend fun insert(category: Category): Long

    /** Inserts defaults with insert-ignore on the unique (name, type) index. */
    suspend fun insertAll(categories: List<Category>)
}
