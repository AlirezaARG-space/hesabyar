package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    fun observeByType(type: TransactionType): Flow<List<Category>>
    suspend fun getById(id: Long): Category?
    suspend fun count(): Int
    suspend fun insertAll(categories: List<Category>)

    /** Assigns (or clears, with null) the category's 50/30/20 bucket. */
    suspend fun updateSpendingBucket(categoryId: Long, bucket: SpendingBucket?)
}
