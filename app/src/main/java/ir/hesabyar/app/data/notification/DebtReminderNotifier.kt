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
import ir.hesabyar.app.MainActivity
import ir.hesabyar.app.R
import ir.hesabyar.app.domain.reminder.DebtReminderAlert
import ir.hesabyar.app.util.PersianDigits

/**
 * Local due-date reminder for a debt. The notification names the debt title and Jalali due date
 * and never contains an amount, so it is safe on the lock screen. Nothing leaves the device.
 */
object DebtReminderNotifier {

    const val CHANNEL_ID = "debt_reminders"
    private const val NOTIFICATION_BASE_ID = 7_400
    private const val NOTIFICATION_ID_SPAN = 10_000L
    private const val REQUEST_CODE = 7_400

    /** Creates the debt reminders channel; safe to call repeatedly. */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یادآور بدهی",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "یادآوری سررسید بدهی‌های سررسیددار، سه روز پیش از تاریخ سررسید"
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** Posts one reminder; returns true only when it was handed to the notification manager. */
    fun notifyDueSoon(context: Context, alert: DebtReminderAlert): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        ensureChannel(context)

        val dueLabel = alert.dueDate.formatShort()
        val title: String
        val text: String
        when (alert.daysLeft) {
            0L -> {
                title = "بدهی امروز سررسید می‌شود"
                text = "بدهی «${alert.title}» امروز ($dueLabel) سررسید می‌شود. " +
                    "برای دیدن جزئیات، حساب‌یار را باز کنید."
            }
            1L -> {
                title = "سررسید بدهی نزدیک است"
                text = "بدهی «${alert.title}» فردا ($dueLabel) سررسید می‌شود. " +
                    "برای دیدن جزئیات، حساب‌یار را باز کنید."
            }
            else -> {
                title = "سررسید بدهی نزدیک است"
                text = "بدهی «${alert.title}» ${PersianDigits.toPersian(alert.daysLeft)} روز دیگر " +
                    "($dueLabel) سررسید می‌شود. برای دیدن جزئیات، حساب‌یار را باز کنید."
            }
        }
        val openApp = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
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
        val id = NOTIFICATION_BASE_ID + (alert.debtId % NOTIFICATION_ID_SPAN).toInt()
        return runCatching {
            manager.notify(id, notification)
            true
        }.getOrDefault(false)
    }
}
