package ir.hesabyar.app.data.update

import ir.hesabyar.app.domain.update.LatestRelease
import ir.hesabyar.app.domain.update.LatestReleaseSource
import ir.hesabyar.app.domain.update.UpdateStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    private class FakeSource(
        var result: Result<LatestRelease>,
    ) : LatestReleaseSource {
        var calls = 0
            private set

        override suspend fun fetchLatestRelease(): Result<LatestRelease> {
            calls += 1
            return result
        }
    }

    private fun release(version: String) = LatestRelease(
        tagName = "v$version",
        versionName = version,
        releaseUrl = "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v$version",
        apkAssetUrl = "https://github.com/AlirezaARG-space/hesabyar/releases/download/v$version/app-release.apk",
        releaseNotes = "تازه‌ها",
        apkSizeBytes = 3_900_000L,
        apkSha256 = "a".repeat(64),
    )

    @Test
    fun `newer release marks an update as available`() = runTest {
        val source = FakeSource(Result.success(release("1.8.0")))
        val checker = AppUpdateChecker(source)

        val state = checker.check("1.7.0-debug")

        assertEquals(1, source.calls)
        assertEquals(UpdateStatus.AVAILABLE, state.status)
        assertEquals("1.8.0", state.latestVersionName)
        assertEquals("1.7.0-debug", state.currentVersionName)
        assertEquals(
            "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.8.0",
            state.releaseUrl,
        )
        assertTrue(state.apkAssetUrl!!.endsWith("/app-release.apk"))
        assertEquals("تازه‌ها", state.releaseNotes)
        assertEquals(3_900_000L, state.apkSizeBytes)
        assertEquals("a".repeat(64), state.apkSha256)
        assertNull(state.errorMessage)
        assertEquals(state, checker.state.value)
    }

    @Test
    fun `same release is up to date for release and debug version names`() = runTest {
        val source = FakeSource(Result.success(release("1.7.0")))
        val checker = AppUpdateChecker(source)

        val releaseState = checker.check("1.7.0")
        assertEquals(UpdateStatus.UP_TO_DATE, releaseState.status)
        assertEquals("1.7.0", releaseState.latestVersionName)

        val debugState = checker.check("1.7.0-debug")
        assertEquals(UpdateStatus.UP_TO_DATE, debugState.status)
        assertEquals(2, source.calls)
    }

    @Test
    fun `older latest release is up to date`() = runTest {
        val source = FakeSource(Result.success(release("1.6.1")))
        val checker = AppUpdateChecker(source)

        val state = checker.check("1.7.0")

        assertEquals(UpdateStatus.UP_TO_DATE, state.status)
        assertEquals("1.6.1", state.latestVersionName)
    }

    @Test
    fun `failure keeps the user-facing message and current version`() = runTest {
        val source = FakeSource(Result.failure(IllegalStateException("اتصال به GitHub برقرار نشد.")))
        val checker = AppUpdateChecker(source)

        val state = checker.check("1.7.0")

        assertEquals(UpdateStatus.FAILED, state.status)
        assertEquals("اتصال به GitHub برقرار نشد.", state.errorMessage)
        assertEquals("1.7.0", state.currentVersionName)
        assertNull(state.latestVersionName)
        assertNull(state.releaseUrl)
        assertEquals(state, checker.state.value)
    }

    @Test
    fun `failure without a message gets a default Persian error`() = runTest {
        val source = FakeSource(Result.failure(RuntimeException()))
        val checker = AppUpdateChecker(source)

        val state = checker.check("1.7.0")

        assertEquals(UpdateStatus.FAILED, state.status)
        assertEquals("بررسی به‌روزرسانی ناموفق بود.", state.errorMessage)
    }
}
