package ir.hesabyar.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ir.hesabyar.app.domain.update.UpdateStatus
import ir.hesabyar.app.presentation.RootViewModel
import ir.hesabyar.app.presentation.navigation.AppNavHost
import ir.hesabyar.app.presentation.onboarding.OnboardingScreen
import ir.hesabyar.app.presentation.security.LockScreen
import ir.hesabyar.app.presentation.theme.HesabYarTheme
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.LocalPrivacyMode
import ir.hesabyar.app.util.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Single activity. Extends [FragmentActivity] because `BiometricPrompt` requires it.
 *
 * Locking is intentionally independent of the database: the Room instance is opened by Hilt
 * before any UI is shown, so a lock screen (or a failed authentication) can never interrupt a
 * migration or leave a half-written transaction.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val rootViewModel: RootViewModel by viewModels()

    /** Set when the process starts locked, or when the app stayed in the background > 30s. */
    private val locked = MutableStateFlow(true)

    /** Transaction opened from a notification tap; consumed once the app is unlocked. */
    private val openTransactionId = MutableStateFlow<Long?>(null)

    private var backgroundedAt = 0L
    private var lastLockPreference: Boolean? = null
    private var onboardingWasComplete = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        locked.value = rootViewModel.appLockEnabled.value
        openTransactionId.value = intent.consumeOpenTransactionId()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                rootViewModel.appLockEnabled.collect { enabled ->
                    val wasEnabled = lastLockPreference
                    if (wasEnabled == false && enabled && onboardingWasComplete) {
                        // Turning the lock on from settings must take effect immediately. The
                        // onboarding flow enables it while the final screen is still showing,
                        // so it must not gate that flow.
                        locked.value = true
                    } else if (wasEnabled == true && !enabled) {
                        locked.value = false
                    }
                    lastLockPreference = enabled
                    onboardingWasComplete = rootViewModel.onboardingCompleted.value
                }
            }
        }

        setContent {
            val amountUnit by rootViewModel.amountUnit.collectAsStateWithLifecycle()
            val privacyMode by rootViewModel.privacyMode.collectAsStateWithLifecycle()
            val themeMode by rootViewModel.themeMode.collectAsStateWithLifecycle()
            val themePalette by rootViewModel.themePalette.collectAsStateWithLifecycle()
            val iconStyle by rootViewModel.iconStyle.collectAsStateWithLifecycle()
            val fontScale by rootViewModel.fontScale.collectAsStateWithLifecycle()
            val fontFamily by rootViewModel.fontFamily.collectAsStateWithLifecycle()
            val appLockEnabled by rootViewModel.appLockEnabled.collectAsStateWithLifecycle()
            val onboardingCompleted by rootViewModel.onboardingCompleted.collectAsStateWithLifecycle()
            val debugLogsEnabled by rootViewModel.debugLogsEnabled.collectAsStateWithLifecycle()
            val isLocked by locked.collectAsStateWithLifecycle()
            val updateState by rootViewModel.updateState.collectAsStateWithLifecycle()
            val transactionToOpen by openTransactionId.collectAsStateWithLifecycle()
            // Set for the current session when the user chooses «بعداً» in the update dialog.
            var dismissedUpdateVersion by rememberSaveable { mutableStateOf<String?>(null) }

            val highContrastTheme = themeMode == AppThemeMode.HIGH_CONTRAST
            val oledTheme = themeMode == AppThemeMode.OLED
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK, AppThemeMode.OLED, AppThemeMode.HIGH_CONTRAST -> true
            }

            LaunchedEffect(oledTheme, highContrastTheme, darkTheme) {
                val bgColor = when {
                    oledTheme || highContrastTheme -> android.graphics.Color.BLACK
                    darkTheme -> android.graphics.Color.parseColor("#090F0E")
                    else -> android.graphics.Color.parseColor("#F1F5F3")
                }
                window.decorView.setBackgroundColor(bgColor)
            }

            // Screenshots/recents thumbnails are blocked only while the user opted into the lock.
            LaunchedEffect(appLockEnabled) {
                if (appLockEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            HesabYarTheme(
                darkTheme = darkTheme,
                oledTheme = oledTheme,
                highContrastTheme = highContrastTheme,
                palette = themePalette,
                iconStyle = iconStyle,
                fontScale = fontScale,
                fontFamily = fontFamily,
            ) {
                // The product is Persian-only for now; force RTL regardless of device locale.
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalAmountUnit provides amountUnit,
                    LocalPrivacyMode provides privacyMode,
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .imePadding(),
                    ) {
                        when {
                            // A previously enabled lock always wins, even mid-onboarding.
                            appLockEnabled && isLocked -> LockScreen(
                                onUnlocked = { locked.value = false },
                            )

                            // First launch: name, optional lock, first account, then home.
                            !onboardingCompleted -> OnboardingScreen(
                                onFinished = { locked.value = false },
                            )

                            else -> AppNavHost(
                                openTransactionId = transactionToOpen,
                                onOpenTransactionHandled = { openTransactionId.value = null },
                            )
                        }

                        if (debugLogsEnabled) {
                            ir.hesabyar.app.presentation.components.AppLogOverlay(
                                modifier = androidx.compose.ui.Modifier.align(
                                    androidx.compose.ui.Alignment.TopEnd,
                                ),
                            )
                        }
                    }

                    val latestVersion = updateState.latestVersionName
                    if (updateState.status == UpdateStatus.AVAILABLE &&
                        latestVersion != null &&
                        onboardingCompleted &&
                        !(appLockEnabled && isLocked) &&
                        dismissedUpdateVersion != latestVersion
                    ) {
                        AlertDialog(
                            onDismissRequest = { dismissedUpdateVersion = latestVersion },
                            title = { Text("به‌روزرسانی موجود است") },
                            text = {
                                Text(
                                    "نسخهٔ جدید حساب‌یار $latestVersion منتشر شده است " +
                                        "(نسخهٔ فعلی شما ${updateState.currentVersionName}). " +
                                        "برای دریافت، صفحهٔ انتشار GitHub را باز کنید.",
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        dismissedUpdateVersion = latestVersion
                                        openReleasePage(updateState.releaseUrl)
                                    },
                                ) {
                                    Text("دریافت نسخهٔ جدید")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { dismissedUpdateVersion = latestVersion },
                                ) {
                                    Text("بعداً")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Auto update check on every app open/foreground; one shared request at a time.
        rootViewModel.checkForUpdates()
        if (!rootViewModel.appLockEnabled.value) {
            backgroundedAt = 0L
            return
        }
        val elapsed = SystemClock.elapsedRealtime() - backgroundedAt
        if (backgroundedAt > 0L && elapsed > BACKGROUND_GRACE_MS) {
            locked.value = true
        }
        backgroundedAt = 0L
    }

    override fun onStop() {
        super.onStop()
        // Rotation/keyboard changes recreate the activity; that is not leaving the app.
        if (!isChangingConfigurations && rootViewModel.appLockEnabled.value) {
            backgroundedAt = SystemClock.elapsedRealtime()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.consumeOpenTransactionId()?.let { openTransactionId.value = it }
    }

    /**
     * Reads and removes the notification tap's transaction ID so activity recreation never
     * re-opens the same detail screen.
     */
    private fun Intent.consumeOpenTransactionId(): Long? {
        val id = getLongExtra(EXTRA_OPEN_TRANSACTION_ID, -1L)
        if (id <= 0L) return null
        removeExtra(EXTRA_OPEN_TRANSACTION_ID)
        return id
    }

    private fun openReleasePage(url: String?) {
        if (url.isNullOrBlank() || !url.startsWith("https://")) return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    companion object {
        const val EXTRA_OPEN_TRANSACTION_ID = "open_transaction_id"
        private const val BACKGROUND_GRACE_MS = 30_000L
    }
}
