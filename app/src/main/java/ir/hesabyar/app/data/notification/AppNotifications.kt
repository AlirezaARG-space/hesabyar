package ir.hesabyar.app.data.notification

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Shared on-device check for whether HesabYar may post local notifications: the Android 13+
 * runtime permission plus the system app-level notification switch. Nothing leaves the device.
 */
object AppNotifications {

    /** True when the runtime POST_NOTIFICATIONS permission still has to be requested. */
    fun needsRuntimePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED

    /** True only when both the runtime permission and the system notification switch allow it. */
    fun areEnabled(context: Context): Boolean =
        !needsRuntimePermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Opens this app's notification page in system settings. */
    fun openSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
