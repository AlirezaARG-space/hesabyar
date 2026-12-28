package ir.hesabyar.app.domain.update

import java.net.URI
import kotlin.math.roundToInt

/** State of the in-app APK download/install flow. */
enum class UpdateDownloadStatus {
    IDLE,
    DOWNLOADING,
    READY,
    NEEDS_PERMISSION,
    FAILED,
}

/** Shared download state observed by the global update dialog and Settings. */
data class UpdateDownloadUiState(
    val status: UpdateDownloadStatus = UpdateDownloadStatus.IDLE,
    val versionName: String? = null,
    val releaseNotes: String? = null,
    /** 0f..1f while downloading; null when the server did not send a length. */
    val progress: Float? = null,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long? = null,
    val apkPath: String? = null,
    val errorMessage: String? = null,
) {
    val percent: Int?
        get() = progress?.let { (it.coerceIn(0f, 1f) * 100f).roundToInt() }
}

/**
 * Pure safety rules for the in-app updater. The download is restricted to the public
 * HesabYar GitHub release asset and GitHub-controlled redirect hosts; nothing else is accepted.
 */
object UpdateDownloadPolicy {
    const val MAX_APK_BYTES: Long = 150L * 1024L * 1024L
    private const val REPO_DOWNLOAD_PREFIX =
        "/AlirezaARG-space/hesabyar/releases/download/"
    private val ALLOWED_ASSET_NAMES = setOf("app-release.apk", "app-debug.apk")

    fun isAllowedAssetUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val path = uri.rawPath.orEmpty()
        val fileName = path.substringAfterLast('/')
        return uri.scheme == "https" &&
            uri.host == "github.com" &&
            path.startsWith(REPO_DOWNLOAD_PREFIX) &&
            fileName in ALLOWED_ASSET_NAMES
    }

    fun isAllowedRedirectUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme == "https" &&
            (host == "github.com" || host.endsWith(".githubusercontent.com"))
    }

    /** Accepts `sha256:<64 hex>` from the GitHub asset digest, or a bare 64-char hex digest. */
    fun normalizeSha256(raw: String?): String? {
        val value = raw?.trim()?.removePrefix("sha256:")?.removePrefix("SHA256:") ?: return null
        if (value.length != 64) return null
        if (!value.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return value.lowercase()
    }
}
