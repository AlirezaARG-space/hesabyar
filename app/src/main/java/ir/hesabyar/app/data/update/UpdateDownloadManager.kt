package ir.hesabyar.app.data.update

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.hesabyar.app.di.ApplicationScope
import ir.hesabyar.app.domain.update.UpdateDownloadStatus
import ir.hesabyar.app.domain.update.UpdateDownloadUiState
import ir.hesabyar.app.domain.update.UpdateUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the in-app update download and installer hand-off for the whole process.
 *
 * A single application-scoped job survives screen changes, exposes progress to the global
 * update dialog and Settings, cancels cleanly, and stores the APK only in the app's private
 * cache directory. Only one download runs at a time.
 */
@Singleton
class UpdateDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadSource: ApkDownloadSource,
    private val installer: ApkInstaller,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private data class DownloadRequest(
        val url: String,
        val sha256: String?,
        val versionName: String,
        val releaseNotes: String?,
        val totalBytes: Long?,
    )

    private val _state = MutableStateFlow(UpdateDownloadUiState())
    val state: StateFlow<UpdateDownloadUiState> = _state.asStateFlow()

    private var job: Job? = null
    private var lastRequest: DownloadRequest? = null

    /** Starts downloading the release described by [update] if it includes an APK asset. */
    fun startFrom(update: UpdateUiState) {
        val url = update.apkAssetUrl ?: return
        start(
            DownloadRequest(
                url = url,
                sha256 = update.apkSha256,
                versionName = update.latestVersionName.orEmpty(),
                releaseNotes = update.releaseNotes,
                totalBytes = update.apkSizeBytes,
            ),
        )
    }

    /** Retries the last failed download. */
    fun retry() {
        val request = lastRequest ?: return
        start(request)
    }

    private fun start(request: DownloadRequest) {
        lastRequest = request
        job?.cancel()
        val destination = apkFile()
        destination.delete()
        File(destination.parentFile, destination.name + ".part").delete()
        _state.value = UpdateDownloadUiState(
            status = UpdateDownloadStatus.DOWNLOADING,
            versionName = request.versionName.ifBlank { null },
            releaseNotes = request.releaseNotes,
            progress = 0f,
            bytesDownloaded = 0L,
            totalBytes = request.totalBytes,
        )
        job = scope.launch {
            val result = downloadSource.download(
                url = request.url,
                destination = destination,
                expectedSha256 = request.sha256,
            ) { bytes, total ->
                _state.update { current ->
                    if (current.status != UpdateDownloadStatus.DOWNLOADING) {
                        current
                    } else {
                        current.copy(
                            bytesDownloaded = bytes,
                            totalBytes = total ?: current.totalBytes,
                            progress = if (total != null && total > 0L) {
                                (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            },
                        )
                    }
                }
            }
            result.fold(
                onSuccess = { file ->
                    _state.update { current ->
                        if (current.status != UpdateDownloadStatus.DOWNLOADING) {
                            current
                        } else {
                            current.copy(
                                status = UpdateDownloadStatus.READY,
                                progress = 1f,
                                bytesDownloaded = file.length(),
                                totalBytes = file.length().takeIf { it > 0L } ?: current.totalBytes,
                                apkPath = file.absolutePath,
                                errorMessage = null,
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _state.update { current ->
                        if (current.status != UpdateDownloadStatus.DOWNLOADING) {
                            current
                        } else {
                            current.copy(
                                status = UpdateDownloadStatus.FAILED,
                                errorMessage = error.message ?: "دانلود به‌روزرسانی ناموفق بود.",
                            )
                        }
                    }
                },
            )
        }
    }

    /** Cancels an active download and clears the downloaded/partial file. */
    fun cancel() {
        job?.cancel()
        job = null
        lastRequest = null
        deleteUpdateFiles()
        _state.value = UpdateDownloadUiState()
    }

    /** Closes the update flow, clearing any downloaded/partial APK. */
    fun dismiss() {
        cancel()
    }

    /**
     * Launches Android's package installer for the downloaded APK. When the user has not
     * allowed this app to install packages yet, the system permission page is opened and the
     * state becomes NEEDS_PERMISSION so the user can return and tap install again.
     */
    fun installDownloaded() {
        val current = _state.value
        if (current.status != UpdateDownloadStatus.READY &&
            current.status != UpdateDownloadStatus.NEEDS_PERMISSION
        ) {
            return
        }
        val file = current.apkPath?.let(::File)
        if (file == null || !file.exists()) {
            _state.update {
                it.copy(
                    status = UpdateDownloadStatus.FAILED,
                    errorMessage = "فایل به‌روزرسانی پیدا نشد؛ دوباره دریافت کنید.",
                )
            }
            return
        }
        if (!installer.canInstallPackages()) {
            _state.update {
                it.copy(status = UpdateDownloadStatus.NEEDS_PERMISSION, errorMessage = null)
            }
            installer.openInstallPermissionSettings()
            return
        }
        val launched = installer.install(file)
        _state.update {
            if (launched) {
                it.copy(status = UpdateDownloadStatus.READY, errorMessage = null)
            } else {
                it.copy(
                    status = UpdateDownloadStatus.FAILED,
                    errorMessage = "برنامهٔ نصب به‌روزرسانی در دسترس نیست.",
                )
            }
        }
    }

    /** Called when the app returns to the foreground, e.g. from the install-permission page. */
    fun refreshPermissionState() {
        _state.update { current ->
            if (current.status == UpdateDownloadStatus.NEEDS_PERMISSION &&
                installer.canInstallPackages()
            ) {
                current.copy(status = UpdateDownloadStatus.READY, errorMessage = null)
            } else {
                current
            }
        }
    }

    private fun apkFile(): File {
        val directory = File(context.cacheDir, "updates")
        if (!directory.exists()) directory.mkdirs()
        return File(directory, "hesabyar-update.apk")
    }

    private fun deleteUpdateFiles() {
        val file = apkFile()
        runCatching { file.delete() }
        runCatching { File(file.parentFile, file.name + ".part").delete() }
    }
}
