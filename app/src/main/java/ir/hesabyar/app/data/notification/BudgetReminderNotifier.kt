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

/**
 * Local, on-device monthly reminder. No data is attached beyond the month name; the
 * notification never includes balances or transactions.
 */
object BudgetReminderNotifier {

    const val CHANNEL_ID = "budget_reminders"
    private const val NOTIFICATION_ID = 7_201
    private const val REQUEST_CODE = 7_201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یادآور بودجه",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "یادآوری تعیین بودجهٔ ماه بعد در روزهای آخر هر ماه"
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyNextMonthBudget(context: Context, nextMonthLabel: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val content = "برای «$nextMonthLabel» هنوز بودجه‌ای تعیین نکرده‌اید. " +
            "همین حالا سقف ماه بعد را برای حساب‌هایتان مشخص کنید."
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
            .setContentTitle("بودجهٔ ماه بعد را تعیین کنید")
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }
}
