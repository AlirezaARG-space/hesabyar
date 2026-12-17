package ir.hesabyar.app.di

import android.content.Context
import android.content.SharedPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ir.hesabyar.app.domain.usecase.HistoricalSmsSyncUseCase
import ir.hesabyar.app.domain.usecase.SmsSyncRunner
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/** CPU-bound background work (e.g. parsing inbox messages for the sender picker). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CpuDispatcher

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @CpuDispatcher
    fun provideCpuDispatcher(): CoroutineDispatcher = Dispatchers.Default

    /** Local-only preferences (display unit, and later privacy/lock toggles). */
    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences =
        context.getSharedPreferences("hesabyar_prefs", Context.MODE_PRIVATE)

    @Provides
    @Singleton
    fun provideSmsSyncRunner(useCase: HistoricalSmsSyncUseCase): SmsSyncRunner =
        SmsSyncRunner { useCase() }
}
