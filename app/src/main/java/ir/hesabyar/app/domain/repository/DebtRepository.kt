package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Debt
import kotlinx.coroutines.flow.Flow

interface DebtRepository {
    fun observeAll(): Flow<List<Debt>>

    suspend fun getAll(): List<Debt>

    /** Creates the debt when [Debt.id] is 0, otherwise updates the existing row. */
    suspend fun upsert(debt: Debt): Long

    suspend fun getById(id: Long): Debt?

    suspend fun deleteById(id: Long)

    /** Adds a repayment on top of the paid amount, capped at the total amount. */
    suspend fun addPayment(id: Long, deltaRials: Long)

    /** Replaces every debt (used by backup restore). */
    suspend fun replaceAll(debts: List<Debt>)
}
