package ir.hesabyar.app.data.backup

import androidx.room.withTransaction
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.CategoryDao
import ir.hesabyar.app.data.local.dao.SavingsGoalDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.local.entity.AccountEntity
import ir.hesabyar.app.data.local.entity.CategoryEntity
import ir.hesabyar.app.data.local.entity.SavingsGoalEntity
import ir.hesabyar.app.data.local.entity.TransactionEntity
import ir.hesabyar.app.domain.backup.BackupAccount
import ir.hesabyar.app.domain.backup.BackupCategory
import ir.hesabyar.app.domain.backup.BackupData
import ir.hesabyar.app.domain.backup.BackupSavingsGoal
import ir.hesabyar.app.domain.backup.BackupSummary
import ir.hesabyar.app.domain.backup.BackupTransaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.BackupRepository
import ir.hesabyar.app.domain.sms.SmsSenderIds
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val savingsGoalDao: SavingsGoalDao,
) : BackupRepository {

    override suspend fun export(): BackupData {
        val accounts = accountDao.getAll().map { entity ->
            BackupAccount(
                id = entity.id,
                bankName = entity.bankName,
                cardNumber = entity.cardNumber,
                accountNumber = entity.accountNumber,
                iban = entity.iban,
                balanceRials = entity.balanceRials,
                smsSenderIds = SmsSenderIds.parse(entity.smsSenderIdsCsv),
                colorHex = entity.colorHex,
                isActive = entity.isActive,
                monthlyBudgetRials = entity.monthlyBudgetRials,
                budgetTag = entity.budgetTag,
            )
        }
        val categories = categoryDao.getAll().map { entity ->
                BackupCategory(
                    id = entity.id,
                    name = entity.name,
                    iconName = entity.iconName,
                    type = entity.type.name,
                    monthlyBudgetRials = entity.monthlyBudgetRials,
                )
            }
        val transactions = transactionDao.getAll().map { entity ->
            BackupTransaction(
                id = entity.id,
                accountId = entity.accountId,
                targetAccountId = entity.targetAccountId,
                type = entity.type.name,
                amountRials = entity.amountRials,
                categoryId = entity.categoryId,
                timestamp = entity.timestamp,
                description = entity.description,
                rawSmsHash = entity.rawSmsHash,
                isManual = entity.isManual,
                balanceAfterRials = entity.balanceAfterRials,
            )
        }
        val goals = savingsGoalDao.getAll().map { entity ->
            BackupSavingsGoal(
                id = entity.id,
                title = entity.title,
                targetAmountRials = entity.targetAmountRials,
                currentAmountRials = entity.currentAmountRials,
                deadlineTimestamp = entity.deadlineTimestamp,
            )
        }

        return BackupData(
            appVersion = BuildConfig.VERSION_NAME,
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            savingsGoals = goals,
        )
    }

    override suspend fun restore(data: BackupData): BackupSummary {
        validate(data)
        val accountIds = data.accounts.map { it.id }.toSet()
        val categoryIds = data.categories.map { it.id }.toSet()

        val validTransactions = data.transactions.filter { transaction ->
            transaction.accountId in accountIds &&
                (transaction.targetAccountId == null || transaction.targetAccountId in accountIds) &&
                (transaction.categoryId == null || transaction.categoryId in categoryIds) &&
                transaction.type in VALID_TYPES
        }
        val skipped = data.transactions.size - validTransactions.size

        database.withTransaction {
            // Children first: accounts delete cascades into transactions.
            transactionDao.deleteAll()
            accountDao.deleteAll()
            categoryDao.deleteAll()
            savingsGoalDao.deleteAll()

            categoryDao.insertAll(
                data.categories.map { category ->
                    CategoryEntity(
                        id = category.id,
                        name = category.name,
                        iconName = category.iconName,
                        type = TransactionType.valueOf(category.type),
                        monthlyBudgetRials = category.monthlyBudgetRials,
                    )
                },
            )
            accountDao.insertAll(
                data.accounts.map { account ->
                    AccountEntity(
                        id = account.id,
                        bankName = account.bankName,
                        cardNumber = account.cardNumber,
                        accountNumber = account.accountNumber,
                        iban = account.iban,
                        balanceRials = account.balanceRials,
                        smsSenderIdsCsv = SmsSenderIds.format(account.smsSenderIds),
                        colorHex = account.colorHex,
                        isActive = account.isActive,
                        monthlyBudgetRials = account.monthlyBudgetRials,
                        budgetTag = account.budgetTag,
                    )
                },
            )
            transactionDao.insertAll(
                validTransactions.map { transaction ->
                    TransactionEntity(
                        id = transaction.id,
                        accountId = transaction.accountId,
                        targetAccountId = transaction.targetAccountId,
                        type = TransactionType.valueOf(transaction.type),
                        amountRials = transaction.amountRials,
                        categoryId = transaction.categoryId,
                        timestamp = transaction.timestamp,
                        description = transaction.description,
                        rawSmsHash = transaction.rawSmsHash,
                        isManual = transaction.isManual,
                        balanceAfterRials = transaction.balanceAfterRials,
                    )
                },
            )
            savingsGoalDao.insertAll(
                data.savingsGoals.map { goal ->
                    SavingsGoalEntity(
                        id = goal.id,
                        title = goal.title,
                        targetAmountRials = goal.targetAmountRials,
                        currentAmountRials = goal.currentAmountRials,
                        deadlineTimestamp = goal.deadlineTimestamp,
                    )
                },
            )
        }

        return BackupSummary(
            accounts = data.accounts.size,
            categories = data.categories.size,
            transactions = validTransactions.size,
            savingsGoals = data.savingsGoals.size,
            skippedTransactions = skipped,
        )
    }

    private fun validate(data: BackupData) {
        if (data.accounts.any { it.id <= 0L }) {
            throw ir.hesabyar.app.domain.backup.BackupFormatException("شناسهٔ حساب در فایل معتبر نیست.")
        }
        if (data.categories.any { it.id <= 0L || it.type !in VALID_TYPES }) {
            throw ir.hesabyar.app.domain.backup.BackupFormatException("دسته‌بندی نامعتبر در فایل پشتیبان.")
        }
        if (data.transactions.any { it.type !in VALID_TYPES || it.amountRials < 0L }) {
            throw ir.hesabyar.app.domain.backup.BackupFormatException("تراکنش نامعتبر در فایل پشتیبان.")
        }
        if (data.accounts.map { it.id }.distinct().size != data.accounts.size) {
            throw ir.hesabyar.app.domain.backup.BackupFormatException("شناسهٔ حساب تکراری است.")
        }
    }

    private companion object {
        val VALID_TYPES = setOf(
            TransactionType.INCOME.name,
            TransactionType.EXPENSE.name,
            TransactionType.INTERNAL_TRANSFER.name,
        )
    }
}
