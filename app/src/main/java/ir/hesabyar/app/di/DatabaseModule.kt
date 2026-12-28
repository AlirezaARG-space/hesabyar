package ir.hesabyar.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.MIGRATION_1_2
import ir.hesabyar.app.data.local.MIGRATION_2_3
import ir.hesabyar.app.data.local.MIGRATION_3_4
import ir.hesabyar.app.data.local.MIGRATION_4_5
import ir.hesabyar.app.data.local.MIGRATION_5_6
import ir.hesabyar.app.data.local.MIGRATION_6_7
import ir.hesabyar.app.data.local.MIGRATION_7_8
import ir.hesabyar.app.data.local.MIGRATION_8_9
import ir.hesabyar.app.data.local.MIGRATION_9_10
import ir.hesabyar.app.data.local.MIGRATION_10_11
import ir.hesabyar.app.data.local.MIGRATION_11_12
import ir.hesabyar.app.data.local.MIGRATION_12_13
import ir.hesabyar.app.data.local.MIGRATION_13_14
import ir.hesabyar.app.data.local.MIGRATION_14_15
import ir.hesabyar.app.data.local.MIGRATION_15_16
import ir.hesabyar.app.data.local.dao.AccountBudgetDao
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.BucketEntryDao
import ir.hesabyar.app.data.local.dao.CategoryDao
import ir.hesabyar.app.data.local.dao.CryptoDao
import ir.hesabyar.app.data.local.dao.DebtDao
import ir.hesabyar.app.data.local.dao.ReconciliationDao
import ir.hesabyar.app.data.local.dao.SavingsGoalDao
import ir.hesabyar.app.data.local.dao.SmsInboxDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "hesabyar.db")
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
            )
            .build()

    @Provides
    fun provideAccountDao(database: AppDatabase): AccountDao = database.accountDao()

    @Provides
    fun provideAccountBudgetDao(database: AppDatabase): AccountBudgetDao =
        database.accountBudgetDao()

    @Provides
    fun provideTransactionDao(database: AppDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideCategoryDao(database: AppDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideBucketEntryDao(database: AppDatabase): BucketEntryDao = database.bucketEntryDao()

    @Provides
    fun provideSavingsGoalDao(database: AppDatabase): SavingsGoalDao = database.savingsGoalDao()

    @Provides
    fun provideDebtDao(database: AppDatabase): DebtDao = database.debtDao()

    @Provides
    fun provideSmsInboxDao(database: AppDatabase): SmsInboxDao = database.smsInboxDao()

    @Provides
    fun provideReconciliationDao(database: AppDatabase): ReconciliationDao =
        database.reconciliationDao()

    @Provides
    fun provideCryptoDao(database: AppDatabase): CryptoDao = database.cryptoDao()
}
