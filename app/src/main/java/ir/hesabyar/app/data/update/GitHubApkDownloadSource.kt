package ir.hesabyar.app.data.update

import ir.hesabyar.app.domain.update.UpdateDownloadPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Failure with a Persian message suitable for the update dialog. */
class UpdateDownloadException(message: String) : Exception(message)

/** Downloads a release APK; injectable so the update manager can be unit-tested. */
interface ApkDownloadSource {
    suspend fun download(
        url: String,
        destination: File,
        expectedSha256: String?,
        onProgress: (bytesDownloaded: Long, totalBytes: Long?) -> Unit,
    ): Result<File>
}

/**
 * Streams the public HesabYar release APK from GitHub into the app's cache directory.
 *
 * Only the exact release asset URL from GitHubReleaseParser is accepted, redirects are limited
 * to GitHub-controlled hosts, the size is capped, and the optional GitHub SHA-256 digest is
 * verified before the file is handed to the installer. No cookies, account or device data are
 * sent; network failures leave any previous partial file removed.
 */
@Singleton
class GitHubApkDownloadSource @Inject constructor() : ApkDownloadSource {

    override suspend fun download(
        url: String,
        destination: File,
        expectedSha256: String?,
        onProgress: (bytesDownloaded: Long, totalBytes: Long?) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val temp = File(destination.parentFile, destination.name + ".part")
        try {
            if (!UpdateDownloadPolicy.isAllowedAssetUrl(url)) {
                throw UpdateDownloadException("نشانی دانلود به‌روزرسانی معتبر نیست.")
            }
            val parent = destination.parentFile
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw UpdateDownloadException("ساخت پوشهٔ به‌روزرسانی ممکن نشد.")
            }
            temp.delete()
            val connection = openWithSafeRedirects(url)
            try {
                val total = connection.contentLengthLong
                    .takeIf { it in 1L..UpdateDownloadPolicy.MAX_APK_BYTES }
                connection.inputStream.use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReportedPercent = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            downloaded += read
                            if (downloaded > UpdateDownloadPolicy.MAX_APK_BYTES) {
                                throw UpdateDownloadException("حجم فایل به‌روزرسانی بیش از حد مجاز است.")
                            }
                            output.write(buffer, 0, read)
                            val percent = if (total != null && total > 0L) {
                                ((downloaded * 100L) / total).toInt()
                            } else {
                                -1
                            }
                            if (percent != lastReportedPercent) {
                                lastReportedPercent = percent
                                onProgress(downloaded, total)
                            }
                        }
                        output.fd.sync()
                        onProgress(downloaded, total)
                        if (downloaded <= 0L) {
                            throw UpdateDownloadException("فایل به‌روزرسانی خالی بود.")
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            val expected = UpdateDownloadPolicy.normalizeSha256(expectedSha256)
            if (expected != null && !expected.equals(sha256(temp), ignoreCase = true)) {
                throw UpdateDownloadException("فایل دانلودشده معتبر نیست؛ دوباره تلاش کنید.")
            }
            if (destination.exists()) destination.delete()
            if (!temp.renameTo(destination)) {
                temp.copyTo(destination, overwrite = true)
                temp.delete()
            }
            Result.success(destination)
        } catch (cancelled: CancellationException) {
            temp.delete()
            throw cancelled
        } catch (error: UpdateDownloadException) {
            temp.delete()
            Result.failure(error)
        } catch (_: IOException) {
            temp.delete()
            Result.failure(
                UpdateDownloadException("دانلود به‌روزرسانی ناموفق بود؛ اتصال اینترنت را بررسی کنید."),
            )
        } catch (_: Exception) {
            temp.delete()
            Result.failure(UpdateDownloadException("دانلود به‌روزرسانی ناموفق بود."))
        }
    }

    private fun openWithSafeRedirects(url: String): HttpURLConnection {
        var current = URI(url).toURL()
        repeat(MAX_REDIRECTS + 1) {
            val connection = current.openConnection() as HttpURLConnection
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/octet-stream")
            connection.setRequestProperty("User-Agent", USER_AGENT)
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    throw UpdateDownloadException("مسیر دانلود به‌روزرسانی نامعتبر بود.")
                }
                val next = URL(current, location)
                if (!UpdateDownloadPolicy.isAllowedRedirectUrl(next.toString())) {
                    throw UpdateDownloadException("مسیر دانلود به‌روزرسانی معتبر نیست.")
                }
                current = next
                return@repeat
            }
            if (code !in 200..299) {
                connection.disconnect()
                throw UpdateDownloadException("دانلود به‌روزرسانی ناموفق بود (کد $code).")
            }
            return connection
        }
        throw UpdateDownloadException("دانلود به‌روزرسانی ناموفق بود؛ تعداد تغییر مسیرها زیاد است.")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val MAX_REDIRECTS = 5
        const val USER_AGENT = "HesabYar-Android"
    }
}
