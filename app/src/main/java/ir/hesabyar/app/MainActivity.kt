package ir.hesabyar.app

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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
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

    private var backgroundedAt = 0L
    private var lastLockPreference: Boolean? = null
    private var onboardingWasComplete = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        locked.value = rootViewModel.appLockEnabled.value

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
            val appLockEnabled by rootViewModel.appLockEnabled.collectAsStateWithLifecycle()
            val onboardingCompleted by rootViewModel.onboardingCompleted.collectAsStateWithLifecycle()
            val isLocked by locked.collectAsStateWithLifecycle()

            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            // Screenshots/recents thumbnails are blocked only while the user opted into the lock.
            LaunchedEffect(appLockEnabled) {
                if (appLockEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            HesabYarTheme(darkTheme = darkTheme) {
                // The product is Persian-only for now; force RTL regardless of device locale.
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalAmountUnit provides amountUnit,
                    LocalPrivacyMode provides privacyMode,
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

                        else -> AppNavHost()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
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

    private companion object {
        const val BACKGROUND_GRACE_MS = 30_000L
    }
}
