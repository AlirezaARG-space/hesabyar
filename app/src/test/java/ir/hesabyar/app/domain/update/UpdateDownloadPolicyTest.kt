package ir.hesabyar.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloadPolicyTest {

    private val validUrl =
        "https://github.com/AlirezaARG-space/hesabyar/releases/download/v1.13.0/app-release.apk"

    @Test
    fun `only the exact HesabYar release asset URL is allowed`() {
        assertTrue(UpdateDownloadPolicy.isAllowedAssetUrl(validUrl))
        assertTrue(
            UpdateDownloadPolicy.isAllowedAssetUrl(
                "https://github.com/AlirezaARG-space/hesabyar/releases/download/v1.13.0/app-debug.apk",
            ),
        )
        assertFalse(UpdateDownloadPolicy.isAllowedAssetUrl("http://github.com/AlirezaARG-space/hesabyar/releases/download/v1/app-release.apk"))
        assertFalse(UpdateDownloadPolicy.isAllowedAssetUrl("https://github.com/other/hesabyar/releases/download/v1/app-release.apk"))
        assertFalse(UpdateDownloadPolicy.isAllowedAssetUrl("https://github.com/AlirezaARG-space/hesabyar/releases/download/v1/other.apk"))
        assertFalse(UpdateDownloadPolicy.isAllowedAssetUrl("https://evil.example/AlirezaARG-space/hesabyar/releases/download/v1/app-release.apk"))
        assertFalse(UpdateDownloadPolicy.isAllowedAssetUrl("javascript:alert(1)"))
    }

    @Test
    fun `redirects stay on GitHub controlled hosts`() {
        assertTrue(UpdateDownloadPolicy.isAllowedRedirectUrl("https://github.com/AlirezaARG-space/hesabyar/releases/download/v1/app-release.apk"))
        assertTrue(UpdateDownloadPolicy.isAllowedRedirectUrl("https://release-assets.githubusercontent.com/github-production-release-asset/123"))
        assertTrue(UpdateDownloadPolicy.isAllowedRedirectUrl("https://objects.githubusercontent.com/some/path"))
        assertFalse(UpdateDownloadPolicy.isAllowedRedirectUrl("https://evil.example/file.apk"))
        assertFalse(UpdateDownloadPolicy.isAllowedRedirectUrl("https://githubusercontent.com.evil.example/file.apk"))
        assertFalse(UpdateDownloadPolicy.isAllowedRedirectUrl("http://release-assets.githubusercontent.com/file.apk"))
    }

    @Test
    fun `sha256 digest accepts GitHub prefix and validates hex length`() {
        val hex = "a".repeat(64)
        assertEquals(hex, UpdateDownloadPolicy.normalizeSha256("sha256:$hex"))
        assertEquals(hex.uppercase(), UpdateDownloadPolicy.normalizeSha256(hex.uppercase())?.uppercase())
        assertNull(UpdateDownloadPolicy.normalizeSha256(null))
        assertNull(UpdateDownloadPolicy.normalizeSha256("sha256:1234"))
        assertNull(UpdateDownloadPolicy.normalizeSha256("sha256:" + "z".repeat(64)))
    }

    @Test
    fun `download progress exposes a bounded rounded percent`() {
        assertEquals(0, UpdateDownloadUiState(progress = -0.5f).percent)
        assertEquals(42, UpdateDownloadUiState(progress = 0.424f).percent)
        assertEquals(100, UpdateDownloadUiState(progress = 1.5f).percent)
        assertNull(UpdateDownloadUiState(progress = null).percent)
    }
}
