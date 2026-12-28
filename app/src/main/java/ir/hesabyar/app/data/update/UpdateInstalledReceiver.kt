package ir.hesabyar.app.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.hesabyar.app.MainActivity

/**
 * Reopens HesabYar after the system package installer replaces it with a downloaded update.
 * Android may still apply background-activity rules; if the launch is not allowed, the user
 * can simply open the freshly updated app from the launcher.
 */
class UpdateInstalledReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(launch) }
    }
}
