package ir.hesabyar.app.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import ir.hesabyar.app.data.debug.AppLogStore
import ir.hesabyar.app.domain.repository.BackupRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.JalaliDate
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Hilt entry point for resolving backup dependencies without a custom WorkManager factory. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupEntryPoint {
    fun backupRepository(): BackupRepository
    fun preferencesRepository(): PreferencesRepository
}

/**
 * Periodic worker running every 4 days when enabled.
 * Builds `hesabyar_auto_YYYY-MM.zip` (full DEFLATE-9 DB + current Jalali month's WebP receipts)
 * and atomically replaces the previous file for the same month in `Download/HesabYarBackups/`.
 */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            AutoBackupEntryPoint::class.java
        )
        val preferences = entryPoint.preferencesRepository()
        if (!preferences.autoBackupEnabled.value) return Result.success()

        val backupRepository = entryPoint.backupRepository()
        val today = JalaliDate.today()
        val monthKey = AutoBackupArchive.monthKeyFor(today)
        var built: AutoBackupArchive.BuiltArchive? = null
        return try {
            val snapshot = backupRepository.export()
            built = AutoBackupArchive.buildMonthlyZip(applicationContext, snapshot, monthKey, today)
            val savedUri = AutoBackupArchive.saveToDownloadsAtomic(applicationContext, built)
                ?: return Result.retry()

            val sizeText = formatSize(built.sizeBytes)
            val status = "آخرین پشتیبان: ${today.formatShort()} • " +
                "${built.fileName} ($sizeText • ${built.receiptCount} رسید)"
            preferences.setAutoBackupStatus(status)
            AppLogStore.info("AutoBackup", "Saved $savedUri ($sizeText, ${built.receiptCount} receipts)")
            Result.success()
        } catch (err: Throwable) {
            AppLogStore.error("AutoBackup", "Automatic backup failed", err)
            preferences.setAutoBackupStatus("خطا در آخرین پشتیبان‌گیری خودکار؛ در نوبت بعد دوباره تلاش می‌شود.")
            Result.retry()
        } finally {
            built?.file?.let { runCatching { if (it.exists()) it.delete() } }
        }
    }

    private fun formatSize(bytes: Long): String {
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.1f MB", kb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }
}

/** Manages the single ON/OFF 4-day automatic backup schedule in WorkManager. */
object AutoBackupScheduler {

    private const val PERIODIC_WORK_NAME = "hesabyar_auto_backup_4d"
    private const val IMMEDIATE_WORK_NAME = "hesabyar_auto_backup_now"

    private fun constraints(): Constraints = Constraints.Builder()
        .setRequiresBatteryNotLow(true)
        .setRequiresStorageNotLow(true)
        .build()

    /** Enables the 4-day schedule and triggers one immediate backup so the user gets instant confirmation. */
    fun enable(context: Context) {
        val periodic = PeriodicWorkRequestBuilder<AutoBackupWorker>(4, TimeUnit.DAYS)
            .setConstraints(constraints())
            .build()
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic
        )
        val immediate = OneTimeWorkRequestBuilder<AutoBackupWorker>().build()
        wm.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            immediate
        )
    }

    /** Ensures the periodic job stays registered on app start without forcing an extra backup each launch. */
    fun rescheduleIfEnabled(context: Context, enabled: Boolean) {
        if (!enabled) return
        val periodic = PeriodicWorkRequestBuilder<AutoBackupWorker>(4, TimeUnit.DAYS)
            .setConstraints(constraints())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
    }

    fun disable(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(PERIODIC_WORK_NAME)
        wm.cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }
}
