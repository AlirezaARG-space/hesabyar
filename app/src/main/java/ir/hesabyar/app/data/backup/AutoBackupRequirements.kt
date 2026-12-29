package ir.hesabyar.app.data.backup

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.PackageManagerCompat
import androidx.core.content.UnusedAppRestrictionsConstants
import java.util.Locale

/**
 * Checks and opens OS/OEM settings required for reliable background automatic backups.
 *
 * No extra manifest permissions are added: battery optimization directs the user to the
 * standard system list (`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`), hibernation uses the
 * official AndroidX `PackageManagerCompat` API, and Xiaomi/HyperOS autostart uses a safe
 * best-effort intent chain with an app-details fallback.
 */
object AutoBackupRequirements {

    data class Status(
        val ignoringBatteryOptimizations: Boolean = false,
        val unusedRestrictionsDisabled: Boolean = false,
        val unusedRestrictionsSupported: Boolean = true,
        val isXiaomiFamily: Boolean = isXiaomiDevice()
    ) {
        fun canEnable(xiaomiAutostartConfirmed: Boolean, disclaimerAccepted: Boolean): Boolean =
            ignoringBatteryOptimizations &&
                unusedRestrictionsDisabled &&
                (!isXiaomiFamily || xiaomiAutostartConfirmed) &&
                disclaimerAccepted
    }

    fun isXiaomiDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.US)
        val brand = Build.BRAND.orEmpty().lowercase(Locale.US)
        return manufacturer.contains("xiaomi") ||
            manufacturer.contains("redmi") ||
            manufacturer.contains("poco") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco")
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return runCatching {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)
    }

    /**
     * Reads battery optimization and unused-app hibernation status asynchronously on the main
     * executor without pulling extra coroutine-guava adapters into the APK.
     */
    fun readStatus(context: Context, onResult: (Status) -> Unit) {
        val appContext = context.applicationContext
        val batteryOk = isIgnoringBatteryOptimizations(appContext)
        val xiaomi = isXiaomiDevice()

        val future = runCatching {
            PackageManagerCompat.getUnusedAppRestrictionsStatus(appContext)
        }.getOrNull()

        if (future == null) {
            onResult(
                Status(
                    ignoringBatteryOptimizations = batteryOk,
                    unusedRestrictionsDisabled = true,
                    unusedRestrictionsSupported = false,
                    isXiaomiFamily = xiaomi
                )
            )
            return
        }

        future.addListener(
            {
                val code = runCatching { future.get() }.getOrDefault(UnusedAppRestrictionsConstants.ERROR)
                val (disabled, supported) = when (code) {
                    UnusedAppRestrictionsConstants.DISABLED -> true to true
                    UnusedAppRestrictionsConstants.API_30_BACKPORT,
                    UnusedAppRestrictionsConstants.API_30,
                    UnusedAppRestrictionsConstants.API_31 -> false to true
                    else -> true to false
                }
                onResult(
                    Status(
                        ignoringBatteryOptimizations = batteryOk,
                        unusedRestrictionsDisabled = disabled,
                        unusedRestrictionsSupported = supported,
                        isXiaomiFamily = xiaomi
                    )
                )
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    fun appDetailsIntent(context: Context): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    )

    fun unusedAppRestrictionsIntent(context: Context): Intent = runCatching {
        IntentCompat.createManageUnusedAppRestrictionsIntent(context, context.packageName)
    }.getOrElse { appDetailsIntent(context) }

    fun batteryOptimizationListIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    /**
     * Launches the first working Xiaomi/HyperOS autostart settings screen, falling back safely
     * to the app info page if the ROM has moved or removed the proprietary activity.
     */
    fun openXiaomiAutostartSettings(context: Context) {
        val candidates = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
            appDetailsIntent(context)
        )
        for (intent in candidates) {
            if (context !is android.app.Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return
        }
    }

    fun openIntentSafely(context: Context, intent: Intent) {
        val started = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!started) {
            runCatching { context.startActivity(appDetailsIntent(context)) }
        }
    }
}
