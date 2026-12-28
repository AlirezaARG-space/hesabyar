package ir.hesabyar.app.domain.update

/** A published GitHub release reduced to the fields the update check needs. */
data class LatestRelease(
    val tagName: String,
    /** Tag without the leading `v` (for example `1.6.1`). */
    val versionName: String,
    val releaseUrl: String,
    val apkAssetUrl: String? = null,
    val publishedAt: String? = null,
    /** Plain-text release notes shown under «تازه‌ها» in the in-app update dialog. */
    val releaseNotes: String? = null,
    val apkSizeBytes: Long? = null,
    /** SHA-256 digest published by GitHub for the APK asset, when present. */
    val apkSha256: String? = null,
)

/** Source of the latest public release; an interface so the checker is unit-testable. */
interface LatestReleaseSource {
    suspend fun fetchLatestRelease(): Result<LatestRelease>
}

enum class UpdateStatus {
    /** No check has finished yet in this process. */
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    FAILED,
}

/** Shared state observed by Settings and by the app-open update dialog. */
data class UpdateUiState(
    val status: UpdateStatus = UpdateStatus.IDLE,
    val currentVersionName: String = "",
    val latestVersionName: String? = null,
    val releaseUrl: String? = null,
    val apkAssetUrl: String? = null,
    val errorMessage: String? = null,
    val releaseNotes: String? = null,
    val apkSizeBytes: Long? = null,
    val apkSha256: String? = null,
)

/**
 * Pure version comparison for release tags such as `v1.6.2` against `BuildConfig.VERSION_NAME`
 * values such as `1.6.1` or `1.6.1-debug`.
 *
 * Only the leading numeric dotted prefix is compared (`1.6.1-debug` -> 1.6.1); an unparseable
 * tag or current version never counts as an update so the app never prompts on garbage.
 */
object AppVersion {

    fun numericParts(raw: String): List<Int>? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val prefix = cleaned.takeWhile { it.isDigit() || it == '.' }
        if (prefix.isEmpty() || prefix.first() == '.' || prefix.last() == '.') return null
        val parts = prefix.split('.').map { part -> part.toIntOrNull() ?: return null }
        return parts.takeIf { it.isNotEmpty() }
    }

    fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = numericParts(candidate) ?: return false
        val currentParts = numericParts(current) ?: return false
        val size = maxOf(candidateParts.size, currentParts.size)
        for (index in 0 until size) {
            val latest = candidateParts.getOrElse(index) { 0 }
            val installed = currentParts.getOrElse(index) { 0 }
            if (latest != installed) return latest > installed
        }
        return false
    }

    /** Strips a leading `v`/`V` for display (`v1.6.1` -> `1.6.1`). */
    fun displayName(raw: String): String = raw.trim().removePrefix("v").removePrefix("V")
}
