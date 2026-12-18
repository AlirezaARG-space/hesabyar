package ir.hesabyar.app.domain.update

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Reads the few fields needed from GitHub's `GET /repos/{owner}/{repo}/releases/latest` response.
 *
 * Pure Kotlin (only the already-bundled Gson tree API, no reflection) so it is unit-testable.
 * Only `https://github.com/...` release pages and `https://...` asset URLs are accepted; anything
 * else is rejected instead of being handed to the browser.
 */
object GitHubReleaseParser {

    private const val RELEASE_ASSET_NAME = "app-release.apk"

    fun parse(body: String): LatestRelease? {
        if (body.isBlank()) return null
        val root = runCatching { JsonParser.parseString(body) }
            .getOrNull()
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?: return null
        val tag = root.stringOrNull("tag_name")?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val releaseUrl = root.stringOrNull("html_url")?.trim().orEmpty()
        if (!releaseUrl.startsWith("https://github.com/")) return null

        val apkAssetUrl = runCatching {
            root.getAsJsonArray("assets")
                ?.asSequence()
                ?.mapNotNull { element ->
                    element.takeIf { it.isJsonObject }?.asJsonObject
                }
                ?.firstOrNull { asset ->
                    asset.stringOrNull("name") == RELEASE_ASSET_NAME
                }
                ?.stringOrNull("browser_download_url")
                ?.trim()
                ?.takeIf { it.startsWith("https://") }
        }.getOrNull()

        return LatestRelease(
            tagName = tag,
            versionName = AppVersion.displayName(tag),
            releaseUrl = releaseUrl,
            apkAssetUrl = apkAssetUrl,
            publishedAt = root.stringOrNull("published_at")?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val element = get(key) ?: return null
        if (element.isJsonNull || !element.isJsonPrimitive) return null
        return runCatching { element.asString }.getOrNull()
    }
}
