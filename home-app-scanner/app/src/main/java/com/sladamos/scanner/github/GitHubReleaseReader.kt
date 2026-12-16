package com.sladamos.scanner.github

import com.sladamos.scanner.AppVersion
import com.sladamos.scanner.AppVersionReader
import com.sladamos.scanner.PhoneRelease
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class GitHubReleaseReader(private val appVersionReader: AppVersionReader, private val tagPrefixes: List<String>) {

    private val apkExtension = ".apk"
    private val previousApkName = Regex("^HomeApp-Android-(.+)-previous\\.bin$")
    private val digestPrefix = "sha256:"
    private val secureScheme = "https://"
    private val sha256Pattern = Regex("^[0-9a-f]{64}$")

    fun newestOf(body: String): PhoneRelease? {
        val phoneReleases = publishedIn(body).mapNotNull { release -> releaseOf(release) }
        return phoneReleases.maxByOrNull { release -> release.version }
    }

    fun releaseBefore(installed: AppVersion, body: String): PhoneRelease? {
        val installedRelease = publishedIn(body).find { release -> versionOf(release) == installed } ?: return null
        return assetsOf(installedRelease).firstNotNullOfOrNull { asset -> previousReleaseOf(asset) }
    }

    private fun publishedIn(body: String): List<JSONObject> {
        return try {
            val releases = JSONArray(body)
            (0 until releases.length())
                .map { index -> releases.getJSONObject(index) }
                .filterNot { release -> release.optBoolean("draft") || release.optBoolean("prerelease") }
        } catch (exception: JSONException) {
            emptyList()
        }
    }

    private fun releaseOf(release: JSONObject): PhoneRelease? {
        val version = versionOf(release) ?: return null
        val apks = assetsOf(release).filter { asset -> asset.optString("name").endsWith(apkExtension) }
        return apks.firstNotNullOfOrNull { apk -> downloadOf(version, apk) }
    }

    private fun previousReleaseOf(asset: JSONObject): PhoneRelease? {
        val name = previousApkName.matchEntire(asset.optString("name")) ?: return null
        val version = appVersionReader.read(name.groupValues[1]) ?: return null
        return downloadOf(version, asset)
    }

    private fun versionOf(release: JSONObject): AppVersion? {
        val tag = release.optString("tag_name")
        val tagPrefix = tagPrefixes.firstOrNull { prefix -> tag.startsWith(prefix) } ?: return appVersionReader.read(tag)
        return appVersionReader.read(tag.removePrefix(tagPrefix))
    }

    private fun assetsOf(release: JSONObject): List<JSONObject> {
        val assets = release.optJSONArray("assets") ?: return emptyList()
        return (0 until assets.length()).mapNotNull { index -> assets.optJSONObject(index) }
    }

    private fun downloadOf(version: AppVersion, asset: JSONObject): PhoneRelease? {
        val apkUrl = asset.optString("browser_download_url")
        val digest = asset.optString("digest")
        val sha256 = digest.removePrefix(digestPrefix).lowercase()
        val safe = apkUrl.startsWith(secureScheme) && digest.startsWith(digestPrefix) && sha256Pattern.matches(sha256)
        return if (safe) PhoneRelease(version, apkUrl, sha256) else null
    }
}
