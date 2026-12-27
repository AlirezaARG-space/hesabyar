package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.PaymentMethod
import kotlinx.coroutines.flow.Flow

interface PaymentMethodRepository {
    fun observeAll(): Flow<List<PaymentMethod>>
    suspend fun getAll(): List<PaymentMethod>
    suspend fun getById(id: Long): PaymentMethod?
    suspend fun getByName(name: String): PaymentMethod?
    suspend fun add(method: PaymentMethod): Long
    suspend fun update(method: PaymentMethod)
    suspend fun delete(id: Long)
    suspend fun seedDefaults()
}
