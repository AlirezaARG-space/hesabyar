package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.AccountBudgetDao
import ir.hesabyar.app.data.local.entity.AccountBudgetEntity
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountBudgetRepositoryImpl @Inject constructor(
    private val accountBudgetDao: AccountBudgetDao,
) : AccountBudgetRepository {

    override fun observeAll(): Flow<List<AccountBudget>> =
        accountBudgetDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeMonth(month: JalaliDate): Flow<List<AccountBudget>> =
        accountBudgetDao.observeMonth(month.year, month.month)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getMonth(month: JalaliDate): List<AccountBudget> =
        accountBudgetDao.getMonth(month.year, month.month).map { it.toDomain() }

    override suspend fun setBudget(accountId: Long, month: JalaliDate, budgetRials: Long?) {
        val amount = budgetRials?.takeIf { it > 0L }
        if (amount == null) {
            accountBudgetDao.delete(accountId, month.year, month.month)
        } else {
            accountBudgetDao.replace(accountId, month.year, month.month, amount)
        }
    }

    override suspend fun hasBudget(month: JalaliDate): Boolean =
        accountBudgetDao.hasAny(month.year, month.month)

    override suspend fun insertAll(budgets: List<AccountBudget>) {
        accountBudgetDao.insertAll(budgets.map { it.toEntity() })
    }

    override suspend fun count(): Int = accountBudgetDao.count()

    private fun AccountBudgetEntity.toDomain(): AccountBudget = AccountBudget(
        accountId = accountId,
        year = year,
        month = month,
        budgetRials = budgetRials,
    )

    private fun AccountBudget.toEntity(): AccountBudgetEntity = AccountBudgetEntity(
        accountId = accountId,
        year = year,
        month = month,
        budgetRials = budgetRials,
    )
}
