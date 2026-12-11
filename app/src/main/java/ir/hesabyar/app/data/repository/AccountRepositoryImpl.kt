package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.MAX_ACCOUNTS
import ir.hesabyar.app.domain.error.AccountLimitReachedException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val accountDao: AccountDao,
) : AccountRepository {

    /** Serialises the count-check + insert so the 6-account limit cannot be raced. */
    private val writeMutex = Mutex()

    override fun observeAccounts(): Flow<List<Account>> =
        accountDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeAccount(id: Long): Flow<Account?> =
        accountDao.observeById(id).map { it?.toDomain() }

    override suspend fun getAccount(id: Long): Account? = accountDao.getById(id)?.toDomain()

    override suspend fun getAccounts(): List<Account> =
        accountDao.getAll().map { it.toDomain() }

    override suspend fun countAccounts(): Int = accountDao.count()

    override suspend fun setBalance(accountId: Long, balanceRials: Long) {
        accountDao.setBalance(accountId, balanceRials)
    }

    override suspend fun setMonthlyBudget(accountId: Long, budgetRials: Long?) {
        accountDao.setMonthlyBudget(accountId, budgetRials?.takeIf { it > 0L })
    }

    override suspend fun setBudgetTag(accountId: Long, tag: String?) {
        accountDao.setBudgetTag(accountId, tag?.trim()?.takeIf { it.isNotEmpty() })
    }

    override suspend fun addAccount(account: Account): Long = writeMutex.withLock {
        if (accountDao.count() >= MAX_ACCOUNTS) {
            throw AccountLimitReachedException(MAX_ACCOUNTS)
        }
        accountDao.insert(account.copy(id = 0L).toEntity())
    }

    override suspend fun updateAccount(account: Account) {
        accountDao.update(account.toEntity())
    }

    override suspend fun deleteAccount(account: Account) {
        accountDao.delete(account.toEntity())
    }
}
