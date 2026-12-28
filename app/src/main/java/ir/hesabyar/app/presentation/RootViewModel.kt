package ir.hesabyar.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.data.update.AppUpdateChecker
import ir.hesabyar.app.data.update.UpdateDownloadManager
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.update.UpdateDownloadUiState
import ir.hesabyar.app.domain.update.UpdateUiState
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Exposes app-wide display preferences to the composition root so every screen reacts
 * to a unit or privacy change immediately. Also runs the once-per-foreground update check.
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val appUpdateChecker: AppUpdateChecker,
    private val updateDownloadManager: UpdateDownloadManager,
) : ViewModel() {

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit
    val privacyMode: StateFlow<Boolean> = preferencesRepository.privacyMode
    val themeMode: StateFlow<AppThemeMode> = preferencesRepository.themeMode
    val appLockEnabled: StateFlow<Boolean> = preferencesRepository.appLockEnabled
    val userName: StateFlow<String> = preferencesRepository.userName
    val onboardingCompleted: StateFlow<Boolean> = preferencesRepository.onboardingCompleted

    val updateState: StateFlow<UpdateUiState> = appUpdateChecker.state
    val updateDownloadState: StateFlow<UpdateDownloadUiState> = updateDownloadManager.state

    /** Called every time the app comes to the foreground (MainActivity.onStart). */
    fun checkForUpdates() {
        viewModelScope.launch {
            appUpdateChecker.check(BuildConfig.VERSION_NAME)
        }
    }

    fun startUpdateDownload() {
        updateDownloadManager.startFrom(appUpdateChecker.state.value)
    }

    fun cancelUpdateDownload() {
        updateDownloadManager.cancel()
    }

    fun retryUpdateDownload() {
        updateDownloadManager.retry()
    }

    fun dismissUpdateDownload() {
        updateDownloadManager.dismiss()
    }

    fun installUpdate() {
        updateDownloadManager.installDownloaded()
    }

    /** Re-checks the install permission after returning from the system settings page. */
    fun refreshUpdatePermissionState() {
        updateDownloadManager.refreshPermissionState()
    }

    fun setPrivacyMode(enabled: Boolean) {
        preferencesRepository.setPrivacyMode(enabled)
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }
}
