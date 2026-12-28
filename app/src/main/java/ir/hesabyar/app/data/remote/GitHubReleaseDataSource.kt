package ir.hesabyar.app.data.remote

import ir.hesabyar.app.BuildConfig
import ir.hesabyar.app.domain.update.GitHubReleaseParser
import ir.hesabyar.app.domain.update.LatestRelease
import ir.hesabyar.app.domain.update.LatestReleaseSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/** User-facing failure with a Persian message shown in Settings. */
class UpdateCheckException(message: String) : Exception(message)

/**
 * Fetches the latest public GitHub release of HesabYar.
 *
 * The request is a single unauthenticated GET to GitHub's public Releases API and carries no
 * account, device or financial data; the installed version stays on the device and is only
 * compared locally by [ir.hesabyar.app.data.update.AppUpdateChecker].
 */
@Singleton
class GitHubReleaseDataSource @Inject constructor() : LatestReleaseSource {

    override suspend fun fetchLatestRelease(): Result<LatestRelease> =
        withContext(Dispatchers.IO) {
            try {
                val body = httpGet(LATEST_RELEASE_URL)
                val release = GitHubReleaseParser.parse(
                    body = body,
                    preferDebugAsset = BuildConfig.DEBUG,
                )
                    ?: throw UpdateCheckException("پاسخ GitHub قابل خواندن نبود.")
                Result.success(release)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: UpdateCheckException) {
                Result.failure(error)
            } catch (error: IOException) {
                Result.failure(
                    UpdateCheckException("اتصال به GitHub برقرار نشد. اتصال اینترنت را بررسی کنید."),
                )
            } catch (error: Exception) {
                Result.failure(UpdateCheckException("بررسی به‌روزرسانی ناموفق بود."))
            }
        }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", USER_AGENT)
            val code = connection.responseCode
            if (code == 403 || code == 429) {
                throw UpdateCheckException(
                    "GitHub موقتاً درخواست را محدود کرده است؛ کمی بعد دوباره امتحان کنید.",
                )
            }
            if (code == 404) {
                throw UpdateCheckException("نسخهٔ انتشار در GitHub پیدا نشد.")
            }
            if (code !in 200..299) {
                throw UpdateCheckException("بررسی به‌روزرسانی ناموفق بود (کد $code).")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/AlirezaARG-space/hesabyar/releases/latest"
        const val TIMEOUT_MS = 8_000
        const val USER_AGENT = "HesabYar-Android"
    }
}
