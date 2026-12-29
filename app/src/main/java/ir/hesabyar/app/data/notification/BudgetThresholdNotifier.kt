package ir.hesabyar.app.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.hesabyar.app.MainActivity
import ir.hesabyar.app.R
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.reminder.BudgetThreshold
import ir.hesabyar.app.domain.reminder.BudgetThresholdAlert
import ir.hesabyar.app.domain.reminder.BudgetThresholdPlanner
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local 80% / 100% monthly budget alerts, evaluated after a transaction write that consumed a
 * budget. The rule itself lives in [BudgetThresholdPlanner]; this class only loads the month's
 * data, posts the notification and remembers which account/threshold pairs were already announced.
 *
 * The notification names the account label and the month and never contains any amount, so it is
 * safe on the lock screen. Nothing here sends data anywhere.
 */
@Singleton
class BudgetThresholdNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val accountRepository: AccountRepository,
    private val budgetRepository: AccountBudgetRepository,
    private val transactionDao: TransactionDao,
    private val preferencesRepository: PreferencesRepository
) {

    /**
     * Entry point called by the transaction repository right after a row is inserted or edited.
     * Only an `EXPENSE` dated inside the running Jalali month can move a monthly 80%/100% meter,
     * so everything else (income, transfers, backdated rows, duplicate SMS) returns immediately.
     */
    suspend fun onTransactionWritten(
        transaction: Transaction,
        previous: Transaction? = null,
        today: JalaliDate = JalaliDate.today()
    ) {
        val month = today.startOfMonth()
        val range = JalaliCalendar.monthRange(month)
        val touchesCurrentMonthExpense = listOfNotNull(transaction, previous).any { row ->
            row.type == TransactionType.EXPENSE && row.timestamp in range
        }
        if (!touchesCurrentMonthExpense) return
        evaluate(month)
    }

    /** Loads [month]'s budgets and spending, then posts one alert per fresh account crossing. */
    suspend fun evaluate(month: JalaliDate) {
        if (!preferencesRepository.budgetNotificationsEnabled.value) return
        val accounts = accountRepository.getAccounts()
        if (accounts.none { it.isActive }) return
        val budgets = budgetRepository.getMonth(month)
        if (budgets.isEmpty()) return

        val range = JalaliCalendar.monthRange(month)
        val spentByAccount = transactionDao
            .sumByAccount(TransactionType.EXPENSE, range.first, range.last)
            .associate { it.accountId to it.spentRials }
        val evaluation = BudgetThresholdPlanner.evaluate(
            month = month,
            accounts = accounts,
            budgets = budgets,
            spentByAccount = spentByAccount,
            reachedKeysAlreadyNotified = preferencesRepository.budgetThresholdNotifiedKeys.value
        )
        if (evaluation.alerts.isEmpty()) return

        val allPosted = evaluation.alerts
            .map { alert -> post(alert) }
            .all { it }
        // Keys are only remembered once the alerts really went out, so a user who enables
        // notifications later still hears about the current state on the next expense.
        if (allPosted) {
            preferencesRepository.addBudgetThresholdNotifiedKeys(evaluation.reachedKeys)
        }
    }

    private fun post(alert: BudgetThresholdAlert): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        ensureChannel(context)
        val monthLabel = alert.month.formatMonthYear()
        val (title, text) = when (alert.threshold) {
            BudgetThreshold.EIGHTY ->
                "به ۸۰٪ بودجهٔ این ماه رسیدید" to
                    "هزینه‌های «${alert.accountLabel}» به ۸۰٪ بودجهٔ $monthLabel رسیده است. " +
                    "برای دیدن جزئیات، حساب‌یار را باز کنید."

            BudgetThreshold.HUNDRED ->
                "به سقف بودجهٔ این ماه رسیدید" to
                    "هزینه‌های «${alert.accountLabel}» به ۱۰۰٪ بودجهٔ $monthLabel رسیده است. " +
                    "برای دیدن جزئیات، حساب‌یار را باز کنید."
        }
        val openApp = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_budget)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .build()
        val id = NOTIFICATION_BASE_ID + (alert.accountId % NOTIFICATION_ID_SPAN).toInt()
        return runCatching {
            manager.notify(id, notification)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_ID = "budget_alerts"
        private const val NOTIFICATION_BASE_ID = 7_300
        private const val NOTIFICATION_ID_SPAN = 10_000L
        private const val REQUEST_CODE = 7_300

        /** Creates the alerts channel; safe to call repeatedly. */
        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "هشدار بودجه",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "اعلان رسیدن هزینه‌های هر حساب به ۸۰٪ و ۱۰۰٪ بودجهٔ ماهانه"
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
