package ir.hesabyar.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseParserTest {

    private val sample = """
        {
          "url": "https://api.github.com/repos/AlirezaARG-space/hesabyar/releases/1",
          "tag_name": "v1.8.0",
          "html_url": "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.8.0",
          "published_at": "2026-12-20T10:30:00Z",
          "body": "Release notes with \"quoted\" text and \n newlines",
          "assets": [
            {
              "name": "app-debug.apk",
              "browser_download_url": "https://github.com/AlirezaARG-space/hesabyar/releases/download/v1.8.0/app-debug.apk"
            },
            {
              "name": "app-release.apk",
              "browser_download_url": "https://github.com/AlirezaARG-space/hesabyar/releases/download/v1.8.0/app-release.apk"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `parses the latest release fields and selects the release APK asset`() {
        val release = GitHubReleaseParser.parse(sample)

        assertNotNull(release)
        assertEquals("v1.8.0", release!!.tagName)
        assertEquals("1.8.0", release.versionName)
        assertEquals(
            "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.8.0",
            release.releaseUrl,
        )
        assertEquals(
            "https://github.com/AlirezaARG-space/hesabyar/releases/download/v1.8.0/app-release.apk",
            release.apkAssetUrl,
        )
        assertEquals("2026-12-20T10:30:00Z", release.publishedAt)
    }

    @Test
    fun `missing assets and published date are optional`() {
        val json = """
            {
              "tag_name": "v1.7.0",
              "html_url": "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.7.0"
            }
        """.trimIndent()

        val release = GitHubReleaseParser.parse(json)

        assertNotNull(release)
        assertEquals("1.7.0", release!!.versionName)
        assertNull(release.apkAssetUrl)
        assertNull(release.publishedAt)
    }

    @Test
    fun `only https asset URLs and github release pages are accepted`() {
        val unsafeAsset = """
            {
              "tag_name": "v1.7.0",
              "html_url": "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.7.0",
              "assets": [
                {"name": "app-release.apk", "browser_download_url": "javascript:alert(1)"}
              ]
            }
        """.trimIndent()
        assertNull(GitHubReleaseParser.parse(unsafeAsset)?.apkAssetUrl)

        val unsafePage = """
            {
              "tag_name": "v1.7.0",
              "html_url": "https://evil.example/AlirezaARG-space/hesabyar"
            }
        """.trimIndent()
        assertNull(GitHubReleaseParser.parse(unsafePage))
    }

    @Test
    fun `malformed or incomplete payloads return null`() {
        assertNull(GitHubReleaseParser.parse(""))
        assertNull(GitHubReleaseParser.parse("   "))
        assertNull(GitHubReleaseParser.parse("not json"))
        assertNull(GitHubReleaseParser.parse("[]"))
        assertNull(GitHubReleaseParser.parse("{}"))
        assertNull(
            GitHubReleaseParser.parse(
                """{"html_url": "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1"}""",
            ),
        )
        assertNull(
            GitHubReleaseParser.parse(
                """{"tag_name": "v1.7.0", "html_url": null}""",
            ),
        )
    }

    @Test
    fun `non-array assets does not crash the parser`() {
        val json = """
            {
              "tag_name": "v1.7.0",
              "html_url": "https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.7.0",
              "assets": "oops"
            }
        """.trimIndent()

        val release = GitHubReleaseParser.parse(json)

        assertNotNull(release)
        assertNull(release!!.apkAssetUrl)
    }
}
