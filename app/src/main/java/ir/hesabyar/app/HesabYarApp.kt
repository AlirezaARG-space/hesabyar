package ir.hesabyar.app

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import ir.hesabyar.app.data.notification.BudgetReminderNotifier
import ir.hesabyar.app.data.notification.BudgetReminderScheduler
import ir.hesabyar.app.data.notification.BudgetThresholdNotifier
import ir.hesabyar.app.data.notification.DebtReminderNotifier
import ir.hesabyar.app.data.notification.DebtReminderScheduler
import ir.hesabyar.app.data.notification.TransactionAlertNotifier
import ir.hesabyar.app.di.ApplicationScope
import ir.hesabyar.app.domain.repository.CryptoRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.usecase.SeedDefaultCategoriesUseCase
import ir.hesabyar.app.util.JalaliDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class HesabYarApp : Application() {

    @Inject
    lateinit var seedDefaultCategories: SeedDefaultCategoriesUseCase

    @Inject
    lateinit var cryptoRepository: CryptoRepository

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        ir.hesabyar.app.data.debug.AppLogStore.installCrashHandler(this)
        ir.hesabyar.app.data.debug.AppLogStore.info(
            TAG,
            "HesabYar v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}, ${BuildConfig.BUILD_TYPE}) " +
                "API ${android.os.Build.VERSION.SDK_INT} ${android.os.Build.MODEL} " +
                "ASR=${ir.hesabyar.app.data.voice.TinyAsrNative.isAvailable} OCR=khatkhan+ketab"
        )
        BudgetReminderNotifier.ensureChannel(this)
        BudgetThresholdNotifier.ensureChannel(this)
        DebtReminderNotifier.ensureChannel(this)
        TransactionAlertNotifier.ensureChannel(this)
        runCatching { BudgetReminderScheduler.schedule(this) }
        runCatching { DebtReminderScheduler.schedule(this) }
        runCatching {
            ir.hesabyar.app.data.backup.AutoBackupScheduler.rescheduleIfEnabled(
                this,
                preferencesRepository.autoBackupEnabled.value
            )
        }
        // The 50/30/20 insight starts at the month this install first ran and may only move
        // forward. Capture it once; upgrades get the month they first launch on 0.9.3.
        if (preferencesRepository.insightStartMonth.value == null) {
            val today = JalaliDate.today()
            preferencesRepository.setInsightStartMonth("${today.year}-${today.month}")
        }
        applicationScope.launch {
            runCatching { seedDefaultCategories() }
                .onFailure {
                    Log.e(TAG, "Seeding default categories failed", it)
                    ir.hesabyar.app.data.debug.AppLogStore.error(TAG, "Seed categories failed", it)
                }
            runCatching { cryptoRepository.seedDefaults() }
                .onFailure {
                    Log.e(TAG, "Seeding crypto catalogue failed", it)
                    ir.hesabyar.app.data.debug.AppLogStore.error(TAG, "Seed crypto failed", it)
                }
        }
    }

    private companion object {
        const val TAG = "HesabYarApp"
    }
}
