package ir.hesabyar.app.data.backup

import androidx.room.withTransaction
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountBudgetDao
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.BucketEntryDao
import ir.hesabyar.app.data.local.dao.CategoryDao
import ir.hesabyar.app.data.local.dao.DebtDao
import ir.hesabyar.app.data.local.dao.PaymentMethodDao
import ir.hesabyar.app.data.local.dao.SavingsGoalDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.local.entity.AccountBudgetEntity
import ir.hesabyar.app.data.local.entity.AccountEntity
import ir.hesabyar.app.data.local.entity.BucketEntryEntity
import ir.hesabyar.app.data.local.entity.CategoryEntity
import ir.hesabyar.app.data.local.entity.DebtEntity
import ir.hesabyar.app.data.local.entity.PaymentMethodEntity
import ir.hesabyar.app.data.local.entity.SavingsGoalEntity
import ir.hesabyar.app.data.local.entity.TransactionEntity
import ir.hesabyar.app.domain.backup.BackupAccount
import ir.hesabyar.app.domain.backup.BackupAccountBudget
import ir.hesabyar.app.domain.backup.BackupBucketEntry
import ir.hesabyar.app.domain.backup.BackupCategory
import ir.hesabyar.app.domain.backup.BackupData
import ir.hesabyar.app.domain.backup.BackupDebt
import ir.hesabyar.app.domain.backup.BackupPaymentMethod
import ir.hesabyar.app.domain.backup.BackupSavingsGoal
import ir.hesabyar.app.domain.backup.BackupSummary
import ir.hesabyar.app.domain.backup.BackupTransaction
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.DEFAULT_OVERDRAFT_RATE_BPS
import ir.hesabyar.app.domain.model.DebtKind
import ir.hesabyar.app.domain.model.DefaultPaymentMethods
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.BackupRepository
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.util.JalaliCalendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val accountDao: AccountDao,
    private val accountBudgetDao: AccountBudgetDao,
    private val categoryDao: CategoryDao,
    private val bucketEntryDao: BucketEntryDao,
    private val transactionDao: TransactionDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val debtDao: DebtDao,
    private val paymentMethodDao: PaymentMethodDao? = null,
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
                budgetTag = entity.budgetTag,
                accountType = entity.accountType.name,
                overdraftLimitRials = entity.overdraftLimitRials,
                overdraftRateBps = entity.overdraftRateBps,
            )
        }
        val budgets = accountBudgetDao.getAll().map { entity ->
            BackupAccountBudget(
                accountId = entity.accountId,
                year = entity.year,
                month = entity.month,
                budgetRials = entity.budgetRials,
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
        val paymentMethods = paymentMethodDao?.getAll().orEmpty().map { entity ->
            BackupPaymentMethod(
                id = entity.id,
                name = entity.name,
                iconName = entity.iconName,
                isDefault = entity.isDefault,
                sortOrder = entity.sortOrder,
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
                debtId = entity.debtId,
                debtAppliedRials = entity.debtAppliedRials,
                paymentMethodId = entity.paymentMethodId,
                attachmentUri = entity.attachmentUri,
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
        val bucketEntries = bucketEntryDao.getAll().map { entity ->
            BackupBucketEntry(
                id = entity.id,
                year = entity.year,
                month = entity.month,
                bucket = entity.bucket.name,
                amountRials = entity.amountRials,
                createdAt = entity.createdAt,
            )
        }

        val debts = debtDao.getAll().map { entity ->
            BackupDebt(
                id = entity.id,
                title = entity.title,
                creditor = entity.creditor,
                kind = entity.kind.name,
                accountId = entity.accountId,
                totalAmountRials = entity.totalAmountRials,
                paidAmountRials = entity.paidAmountRials,
                isContinuous = entity.isContinuous,
                dueTimestamp = entity.dueTimestamp,
                createdAt = entity.createdAt,
                autoLinkSms = entity.autoLinkSms,
            )
        }

        return BackupData(
            appVersion = BuildConfig.VERSION_NAME,
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            savingsGoals = goals,
            accountBudgets = budgets,
            bucketEntries = bucketEntries,
            debts = debts,
            paymentMethods = paymentMethods,
        )
    }

    override suspend fun restore(data: BackupData): BackupSummary {
        validate(data)
        val accountIds = data.accounts.map { it.id }.toSet()
        val categoryIds = data.categories.map { it.id }.toSet()
        val validPaymentMethods = data.paymentMethods
            .filter { it.id > 0L && it.name.isNotBlank() }
            .distinctBy { it.id }
            .distinctBy { it.name.trim() }
        val paymentMethodIds = validPaymentMethods.map { it.id }.toSet()

        val validTransactions = data.transactions.filter { transaction ->
            transaction.accountId in accountIds &&
                (transaction.targetAccountId == null || transaction.targetAccountId in accountIds) &&
                (transaction.categoryId == null || transaction.categoryId in categoryIds) &&
                transaction.type in VALID_TYPES
        }
        val skipped = data.transactions.size - validTransactions.size

        val validBudgets = data.accountBudgets
            .filter { budget ->
                budget.accountId in accountIds &&
                    budget.budgetRials > 0L &&
                    budget.month in 1..12 &&
                    budget.year > 0
            }
            .distinctBy { it.accountId to (it.year to it.month) }
        // A 0.7.1 backup has no per-month rows; keep its single budget for the current month.
        val legacyBudgets = if (data.accountBudgets.isEmpty()) {
            val today = JalaliCalendar.today()
            data.accounts.mapNotNull { account ->
                val legacy = account.monthlyBudgetRials
                if (legacy != null && legacy > 0L) {
                    BackupAccountBudget(
                        accountId = account.id,
                        year = today.year,
                        month = today.month,
                        budgetRials = legacy,
                    )
                } else {
                    null
                }
            }
        } else {
            emptyList()
        }
        val validBucketEntries = data.bucketEntries
            .filter { entry ->
                entry.id > 0L &&
                    entry.bucket in VALID_BUCKETS &&
                    entry.amountRials > 0L &&
                    entry.month in 1..12 &&
                    entry.year > 0
            }
            .distinctBy { it.id }
        val validDebts = data.debts
            .filter { debt ->
                debt.id > 0L &&
                    debt.title.isNotBlank() &&
                    debt.kind in VALID_DEBT_KINDS &&
                    debt.totalAmountRials > 0L &&
                    debt.paidAmountRials in 0L..debt.totalAmountRials
            }
            .distinctBy { it.id }
        // Links are only kept when both sides exist and the applied part is a positive expense amount.
        val validDebtIds = validDebts.map { it.id }.toSet()

        database.withTransaction {
            // Children first: accounts delete cascades into transactions and budgets.
            transactionDao.deleteAll()
            accountBudgetDao.deleteAll()
            debtDao.deleteAll()
            accountDao.deleteAll()
            categoryDao.deleteAll()
            paymentMethodDao?.deleteAll()
            bucketEntryDao.deleteAll()
            savingsGoalDao.deleteAll()

            if (paymentMethodDao != null) {
                if (validPaymentMethods.isNotEmpty()) {
                    paymentMethodDao.insertAll(
                        validPaymentMethods.map { method ->
                            PaymentMethodEntity(
                                id = method.id,
                                name = method.name.trim(),
                                iconName = method.iconName,
                                isDefault = method.isDefault,
                                sortOrder = method.sortOrder,
                            )
                        },
                    )
                } else {
                    // Restore defaults when importing an older backup that predates v12.
                    paymentMethodDao.insertIgnoreAll(
                        DefaultPaymentMethods.seedList.map { method ->
                            PaymentMethodEntity(
                                name = method.name,
                                iconName = method.iconName,
                                isDefault = method.isDefault,
                                sortOrder = method.sortOrder,
                            )
                        },
                    )
                }
            }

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
                    val normalizedType = runCatching { AccountType.valueOf(account.accountType) }
                        .getOrDefault(AccountType.CURRENT)
                    AccountEntity(
                        id = account.id,
                        bankName = account.bankName,
                        cardNumber = account.cardNumber
                            ?.let { ir.hesabyar.app.util.PersianDigits.normalize(it).trim() }
                            ?.takeIf { it.isNotBlank() },
                        accountNumber = account.accountNumber
                            ?.let { ir.hesabyar.app.util.PersianDigits.normalize(it).trim() },
                        iban = account.iban
                            ?.let { ir.hesabyar.app.util.PersianDigits.normalize(it).trim().uppercase() },
                        balanceRials = account.balanceRials,
                        smsSenderIdsCsv = SmsSenderIds.format(
                            account.smsSenderIds.map { ir.hesabyar.app.util.PersianDigits.normalize(it) },
                        ),
                        colorHex = account.colorHex,
                        isActive = account.isActive,
                        budgetTag = account.budgetTag,
                        accountType = normalizedType,
                        overdraftLimitRials = if (normalizedType == AccountType.CURRENT) {
                            account.overdraftLimitRials.coerceAtLeast(0L)
                        } else {
                            0L
                        },
                        overdraftRateBps = if (normalizedType == AccountType.CURRENT) {
                            account.overdraftRateBps.coerceIn(0, 10_000)
                        } else {
                            DEFAULT_OVERDRAFT_RATE_BPS
                        },
                    )
                },
            )
            accountBudgetDao.insertAll(
                (validBudgets + legacyBudgets).map { budget ->
                    AccountBudgetEntity(
                        accountId = budget.accountId,
                        year = budget.year,
                        month = budget.month,
                        budgetRials = budget.budgetRials,
                    )
                },
            )
            transactionDao.insertAll(
                validTransactions.map { transaction ->
                    val linkDebtId = transaction.debtId?.takeIf { debtId ->
                        transaction.type == TransactionType.EXPENSE.name &&
                            debtId in validDebtIds &&
                            (transaction.debtAppliedRials ?: 0L) > 0L
                    }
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
                        debtId = linkDebtId,
                        debtAppliedRials = linkDebtId?.let {
                            (transaction.debtAppliedRials ?: 0L)
                                .coerceIn(0L, transaction.amountRials)
                        },
                        paymentMethodId = transaction.paymentMethodId?.takeIf { it in paymentMethodIds },
                        attachmentUri = transaction.attachmentUri?.takeIf { it.isNotBlank() },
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
            bucketEntryDao.insertAll(
                validBucketEntries.map { entry ->
                    BucketEntryEntity(
                        id = entry.id,
                        year = entry.year,
                        month = entry.month,
                        bucket = SpendingBucket.valueOf(entry.bucket),
                        amountRials = entry.amountRials,
                        createdAt = entry.createdAt,
                    )
                },
            )
            debtDao.insertAll(
                validDebts.map { debt ->
                    val continuous = debt.isContinuous || debt.dueTimestamp == null
                    DebtEntity(
                        id = debt.id,
                        title = debt.title,
                        creditor = debt.creditor,
                        kind = DebtKind.valueOf(debt.kind),
                        accountId = debt.accountId?.takeIf { it in accountIds },
                        totalAmountRials = debt.totalAmountRials,
                        paidAmountRials = debt.paidAmountRials,
                        isContinuous = continuous,
                        dueTimestamp = if (continuous) null else debt.dueTimestamp,
                        createdAt = debt.createdAt,
                        autoLinkSms = debt.autoLinkSms && debt.kind == DebtKind.BANK.name &&
                            debt.accountId != null,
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
            accountBudgets = validBudgets.size + legacyBudgets.size,
            bucketEntries = validBucketEntries.size,
            debts = validDebts.size,
            paymentMethods = validPaymentMethods.size,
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
        val badOverdraft = data.accounts.any { account ->
            val type = runCatching { AccountType.valueOf(account.accountType) }
                .getOrDefault(AccountType.CURRENT)
            val limit = account.overdraftLimitRials.coerceAtLeast(0L)
            account.overdraftLimitRials < 0L ||
                account.overdraftRateBps !in 0..10_000 ||
                (account.balanceRials < 0L && (type != AccountType.CURRENT || account.balanceRials < -limit))
        }
        if (badOverdraft) {
            throw ir.hesabyar.app.domain.backup.BackupFormatException(
                "اطلاعات اضافه برداشت حساب در فایل پشتیبان معتبر نیست.",
            )
        }
    }

    private companion object {
        val VALID_TYPES = setOf(
            TransactionType.INCOME.name,
            TransactionType.EXPENSE.name,
            TransactionType.INTERNAL_TRANSFER.name,
        )
        val VALID_BUCKETS = SpendingBucket.entries.map { it.name }.toSet()
        val VALID_DEBT_KINDS = DebtKind.entries.map { it.name }.toSet()
    }
}
