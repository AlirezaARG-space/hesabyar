package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.PaymentMethodDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.DefaultPaymentMethods
import ir.hesabyar.app.domain.model.PaymentMethod
import ir.hesabyar.app.domain.repository.PaymentMethodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentMethodRepositoryImpl @Inject constructor(
    private val dao: PaymentMethodDao,
) : PaymentMethodRepository {

    override fun observeAll(): Flow<List<PaymentMethod>> =
        dao.observeAll()
            .distinctUntilChanged()
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAll(): List<PaymentMethod> =
        dao.getAll().map { it.toDomain() }

    override suspend fun getById(id: Long): PaymentMethod? =
        dao.getById(id)?.toDomain()

    override suspend fun getByName(name: String): PaymentMethod? =
        dao.getByName(name.trim())?.toDomain()

    override suspend fun add(method: PaymentMethod): Long {
        val cleanName = method.name.trim()
        require(cleanName.isNotEmpty()) { "نام روش پرداخت نمی‌تواند خالی باشد." }
        val existing = dao.getByName(cleanName)
        if (existing != null) {
            throw IllegalArgumentException("روش پرداخت «$cleanName» قبلاً ثبت شده است.")
        }
        val nextSort = if (method.sortOrder > 0) method.sortOrder else dao.maxSortOrder() + 1
        return dao.insert(
            method.copy(
                id = 0L,
                name = cleanName,
                sortOrder = nextSort,
            ).toEntity(),
        )
    }

    override suspend fun update(method: PaymentMethod) {
        val cleanName = method.name.trim()
        require(cleanName.isNotEmpty()) { "نام روش پرداخت نمی‌تواند خالی باشد." }
        val duplicate = dao.getByName(cleanName)
        if (duplicate != null && duplicate.id != method.id) {
            throw IllegalArgumentException("روش پرداخت «$cleanName» قبلاً ثبت شده است.")
        }
        dao.update(method.copy(name = cleanName).toEntity())
    }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun seedDefaults() {
        dao.insertIgnoreAll(DefaultPaymentMethods.seedList.map { it.toEntity() })
    }
}
