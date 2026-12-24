package ir.hesabyar.app.data.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import ir.hesabyar.app.domain.reminder.DebtReminderPlanner
import ir.hesabyar.app.domain.repository.DebtRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.JalaliDate
import java.util.concurrent.TimeUnit

/** Dependencies the debt reminder worker needs; resolved without a custom WorkManager factory. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DebtReminderEntryPoint {
    fun debtRepository(): DebtRepository
    fun preferencesRepository(): PreferencesRepository
}

/**
 * Daily check for debt due dates. Active due-dated debts within the reminder window get a local
 * notification once per due date; continuous and settled debts are ignored by the planner.
 * Keys are only remembered when the notifications actually went out, so enabling notifications
 * later still lets the next daily run report a still-due debt.
 */
class DebtReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            DebtReminderEntryPoint::class.java,
        )
        val debts = entryPoint.debtRepository().getAll()
        if (debts.isEmpty()) return Result.success()
        val preferences = entryPoint.preferencesRepository()
        if (!preferences.debtNotificationsEnabled.value) return Result.success()
        val evaluation = DebtReminderPlanner.evaluate(
            debts = debts,
            today = JalaliDate.today(),
            notifiedKeys = preferences.debtReminderNotifiedKeys.value,
        )
        if (evaluation.alerts.isEmpty()) return Result.success()

        val allPosted = evaluation.alerts
            .map { alert -> DebtReminderNotifier.notifyDueSoon(applicationContext, alert) }
            .all { it }
        if (allPosted) {
            preferences.addDebtReminderNotifiedKeys(evaluation.keysToMark)
        }
        return Result.success()
    }
}

/** Enqueues one unique daily debt reminder worker; safe to call on every app start. */
object DebtReminderScheduler {

    private const val WORK_NAME = "debt_due_reminders"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<DebtReminderWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
