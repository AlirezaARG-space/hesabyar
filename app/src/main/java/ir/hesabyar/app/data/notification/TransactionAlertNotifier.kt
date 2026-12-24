package ir.hesabyar.app.data.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.hesabyar.app.MainActivity
import ir.hesabyar.app.R
import ir.hesabyar.app.domain.repository.PreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local prompt posted after a live bank SMS is recorded as a transaction:
 * «می‌خوای بنویسی برای چی بوده؟» — tapping it opens that transaction's detail screen where the
 * category can be picked right there.
 *
 * The notification never contains an amount or the raw SMS text. Tapping it launches
 * [MainActivity] with [MainActivity.EXTRA_OPEN_TRANSACTION_ID] so the app opens the detail screen
 * (after unlocking, if the app lock is on). Nothing leaves the device.
 */
@Singleton
class TransactionAlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
) {

    /** Returns true only when the alert was handed to the notification manager. */
    @SuppressLint("MissingPermission") // Guarded by AppNotifications.areEnabled just below.
    fun notifyNewTransaction(transactionId: Long): Boolean {
        if (transactionId <= 0L) return false
        if (!preferencesRepository.transactionAlertsEnabled.value) return false
        if (!AppNotifications.areEnabled(context)) return false
        ensureChannel(context)

        val openTransaction = PendingIntent.getActivity(
            context,
            REQUEST_CODE_BASE + (transactionId % REQUEST_CODE_SPAN).toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_TRANSACTION_ID, transactionId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_budget)
            .setContentTitle(TITLE)
            .setContentText(MESSAGE)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$MESSAGE\n$HINT"),
            )
            .setContentIntent(openTransaction)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val id = NOTIFICATION_BASE_ID + (transactionId % NOTIFICATION_ID_SPAN).toInt()
        return runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_ID = "transaction_alerts"
        const val TITLE = "تراکنش جدید ثبت شد"
        const val MESSAGE = "می‌خوای بنویسی برای چی بوده؟"
        const val HINT = "برای دیدن جزئیات و انتخاب دسته‌بندی لمس کنید."
        private const val NOTIFICATION_BASE_ID = 7_500
        private const val NOTIFICATION_ID_SPAN = 10_000L
        private const val REQUEST_CODE_BASE = 7_500
        private const val REQUEST_CODE_SPAN = 10_000L

        /** Creates the transaction alerts channel; safe to call repeatedly. */
        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تراکنش‌های جدید",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "یادآوری دسته‌بندی تراکنش‌های جدیدی که از پیامک بانکی ثبت می‌شوند"
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
