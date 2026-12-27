package ir.hesabyar.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.hesabyar.app.data.backup.BackupRepositoryImpl
import ir.hesabyar.app.data.repository.AccountBudgetRepositoryImpl
import ir.hesabyar.app.data.repository.AccountRepositoryImpl
import ir.hesabyar.app.data.repository.BucketEntryRepositoryImpl
import ir.hesabyar.app.data.repository.CategoryRepositoryImpl
import ir.hesabyar.app.data.repository.CryptoPriceRepositoryImpl
import ir.hesabyar.app.data.repository.CryptoRepositoryImpl
import ir.hesabyar.app.data.repository.DebtLinkRepositoryImpl
import ir.hesabyar.app.data.repository.DebtRepositoryImpl
import ir.hesabyar.app.data.repository.PaymentMethodRepositoryImpl
import ir.hesabyar.app.data.repository.PreferencesRepositoryImpl
import ir.hesabyar.app.data.repository.ReconciliationRepositoryImpl
import ir.hesabyar.app.data.repository.SavingsGoalRepositoryImpl
import ir.hesabyar.app.data.repository.SmsInboxRepositoryImpl
import ir.hesabyar.app.data.repository.TransactionRepositoryImpl
import ir.hesabyar.app.data.sms.SmsInboxReader
import ir.hesabyar.app.data.sms.SmsInboxSource
import ir.hesabyar.app.data.remote.GitHubReleaseDataSource
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.BackupRepository
import ir.hesabyar.app.domain.repository.BucketEntryRepository
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.CryptoPriceRepository
import ir.hesabyar.app.domain.repository.CryptoRepository
import ir.hesabyar.app.domain.repository.DebtLinkRepository
import ir.hesabyar.app.domain.repository.DebtRepository
import ir.hesabyar.app.domain.repository.PaymentMethodRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SavingsGoalRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.domain.update.LatestReleaseSource
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    abstract fun bindAccountBudgetRepository(
        impl: AccountBudgetRepositoryImpl,
    ): AccountBudgetRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindPaymentMethodRepository(
        impl: PaymentMethodRepositoryImpl,
    ): PaymentMethodRepository

    @Binds
    @Singleton
    abstract fun bindBucketEntryRepository(
        impl: BucketEntryRepositoryImpl,
    ): BucketEntryRepository

    @Binds
    @Singleton
    abstract fun bindSavingsGoalRepository(impl: SavingsGoalRepositoryImpl): SavingsGoalRepository

    @Binds
    @Singleton
    abstract fun bindDebtRepository(impl: DebtRepositoryImpl): DebtRepository

    @Binds
    @Singleton
    abstract fun bindDebtLinkRepository(impl: DebtLinkRepositoryImpl): DebtLinkRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindSmsInboxRepository(impl: SmsInboxRepositoryImpl): SmsInboxRepository

    @Binds
    @Singleton
    abstract fun bindSmsInboxSource(impl: SmsInboxReader): SmsInboxSource

    @Binds
    @Singleton
    abstract fun bindReconciliationRepository(
        impl: ReconciliationRepositoryImpl,
    ): ReconciliationRepository

    @Binds
    @Singleton
    abstract fun bindCryptoRepository(impl: CryptoRepositoryImpl): CryptoRepository

    @Binds
    @Singleton
    abstract fun bindCryptoPriceRepository(
        impl: CryptoPriceRepositoryImpl,
    ): CryptoPriceRepository

    @Binds
    @Singleton
    abstract fun bindLatestReleaseSource(impl: GitHubReleaseDataSource): LatestReleaseSource
}
