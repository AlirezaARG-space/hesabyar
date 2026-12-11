package ir.hesabyar.app

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import ir.hesabyar.app.data.notification.BudgetReminderNotifier
import ir.hesabyar.app.data.notification.BudgetReminderScheduler
import ir.hesabyar.app.di.ApplicationScope
import ir.hesabyar.app.domain.repository.CryptoRepository
import ir.hesabyar.app.domain.usecase.SeedDefaultCategoriesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class HesabYarApp : Application() {

    @Inject
    lateinit var seedDefaultCategories: SeedDefaultCategoriesUseCase

    @Inject
    lateinit var cryptoRepository: CryptoRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        BudgetReminderNotifier.ensureChannel(this)
        runCatching { BudgetReminderScheduler.schedule(this) }
        applicationScope.launch {
            runCatching { seedDefaultCategories() }
                .onFailure { Log.e(TAG, "Seeding default categories failed", it) }
            runCatching { cryptoRepository.seedDefaults() }
                .onFailure { Log.e(TAG, "Seeding crypto catalogue failed", it) }
        }
    }

    private companion object {
        const val TAG = "HesabYarApp"
    }
}
