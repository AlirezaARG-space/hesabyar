package ir.hesabyar.app.data.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.ExistingPeriodicWorkPolicy
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import ir.hesabyar.app.domain.reminder.BudgetReminderPlanner
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.JalaliDate
import java.util.concurrent.TimeUnit

/** Dependencies the worker needs; resolved without a custom WorkManager factory. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface BudgetReminderEntryPoint {
    fun accountBudgetRepository(): AccountBudgetRepository
    fun accountRepository(): AccountRepository
    fun preferencesRepository(): PreferencesRepository
}

/**
 * Daily check that posts the "plan next month" reminder in the last days of a Jalali month.
 *
 * The decision lives in [BudgetReminderPlanner] and the preference key makes it once per
 * upcoming month; outside the window the worker exits immediately without touching the database.
 */
class BudgetReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val today = JalaliDate.today()
        if (!BudgetReminderPlanner.isReminderWindow(today)) return Result.success()

        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            BudgetReminderEntryPoint::class.java,
        )
        val budgets = entryPoint.accountBudgetRepository()
        val accounts = entryPoint.accountRepository()
        val preferences = entryPoint.preferencesRepository()
        if (!preferences.budgetNotificationsEnabled.value) return Result.success()

        val decision = BudgetReminderPlanner.decide(
            today = today,
            hasActiveAccounts = accounts.getAccounts().any { it.isActive },
            nextMonthHasBudget = budgets.hasBudget(BudgetReminderPlanner.nextMonth(today)),
            lastNotifiedMonthKey = preferences.budgetReminderNotifiedMonth.value,
        )
        if (!decision.shouldNotify) return Result.success()

        BudgetReminderNotifier.notifyNextMonthBudget(
            applicationContext,
            decision.nextMonth.formatMonthYear(),
        )
        preferences.setBudgetReminderNotifiedMonth(decision.nextMonthKey)
        return Result.success()
    }
}

/** Enqueues one unique daily worker; safe to call on every app start. */
object BudgetReminderScheduler {

    private const val WORK_NAME = "budget_month_end_reminder"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<BudgetReminderWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
