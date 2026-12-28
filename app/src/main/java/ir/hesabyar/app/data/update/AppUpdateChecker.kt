package ir.hesabyar.app.data.update

import ir.hesabyar.app.domain.update.AppVersion
import ir.hesabyar.app.domain.update.LatestReleaseSource
import ir.hesabyar.app.domain.update.UpdateStatus
import ir.hesabyar.app.domain.update.UpdateUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single shared update checker used both by the app-open auto check (RootViewModel) and by the
 * manual «بررسی به‌روزرسانی» button in Settings. Only one request runs at a time; state lives in
 * memory for the current process (nothing is persisted or sent anywhere).
 */
@Singleton
class AppUpdateChecker @Inject constructor(
    private val source: LatestReleaseSource,
) {
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val mutex = Mutex()

    suspend fun check(currentVersionName: String): UpdateUiState {
        if (!mutex.tryLock()) return _state.value
        return try {
            _state.value = UpdateUiState(
                status = UpdateStatus.CHECKING,
                currentVersionName = currentVersionName,
            )
            val result = source.fetchLatestRelease()
            val next = result.fold(
                onSuccess = { release ->
                    val available = AppVersion.isNewer(release.versionName, currentVersionName)
                    UpdateUiState(
                        status = if (available) UpdateStatus.AVAILABLE else UpdateStatus.UP_TO_DATE,
                        currentVersionName = currentVersionName,
                        latestVersionName = release.versionName,
                        releaseUrl = release.releaseUrl,
                        apkAssetUrl = release.apkAssetUrl,
                        releaseNotes = release.releaseNotes,
                        apkSizeBytes = release.apkSizeBytes,
                        apkSha256 = release.apkSha256,
                    )
                },
                onFailure = { error ->
                    UpdateUiState(
                        status = UpdateStatus.FAILED,
                        currentVersionName = currentVersionName,
                        errorMessage = error.message ?: "بررسی به‌روزرسانی ناموفق بود.",
                    )
                },
            )
            _state.value = next
            next
        } catch (cancelled: CancellationException) {
            _state.value = UpdateUiState(
                status = UpdateStatus.IDLE,
                currentVersionName = currentVersionName,
            )
            throw cancelled
        } finally {
            mutex.unlock()
        }
    }
}
