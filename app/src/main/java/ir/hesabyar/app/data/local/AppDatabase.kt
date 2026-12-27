package ir.hesabyar.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ir.hesabyar.app.data.local.dao.AccountBudgetDao
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.BucketEntryDao
import ir.hesabyar.app.data.local.dao.CategoryDao
import ir.hesabyar.app.data.local.dao.CryptoDao
import ir.hesabyar.app.data.local.dao.DebtDao
import ir.hesabyar.app.data.local.dao.PaymentMethodDao
import ir.hesabyar.app.data.local.dao.ReconciliationDao
import ir.hesabyar.app.data.local.dao.SavingsGoalDao
import ir.hesabyar.app.data.local.dao.SmsInboxDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.local.entity.AccountBudgetEntity
import ir.hesabyar.app.data.local.entity.AccountEntity
import ir.hesabyar.app.data.local.entity.BucketEntryEntity
import ir.hesabyar.app.data.local.entity.CategoryEntity
import ir.hesabyar.app.data.local.entity.CryptoAssetEntity
import ir.hesabyar.app.data.local.entity.CryptoWalletEntity
import ir.hesabyar.app.data.local.entity.DebtEntity
import ir.hesabyar.app.data.local.entity.PaymentMethodEntity
import ir.hesabyar.app.data.local.entity.ReconciliationEntity
import ir.hesabyar.app.data.local.entity.SavingsGoalEntity
import ir.hesabyar.app.data.local.entity.SmsInboxEntity
import ir.hesabyar.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        AccountBudgetEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        SavingsGoalEntity::class,
        SmsInboxEntity::class,
        ReconciliationEntity::class,
        CryptoAssetEntity::class,
        CryptoWalletEntity::class,
        BucketEntryEntity::class,
        DebtEntity::class,
        PaymentMethodEntity::class,
    ],
    version = 13,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun accountBudgetDao(): AccountBudgetDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun bucketEntryDao(): BucketEntryDao
    abstract fun debtDao(): DebtDao
    abstract fun paymentMethodDao(): PaymentMethodDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun smsInboxDao(): SmsInboxDao
    abstract fun reconciliationDao(): ReconciliationDao
    abstract fun cryptoDao(): CryptoDao
}
