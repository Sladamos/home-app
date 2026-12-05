package com.sladamos.scanner.github

import com.sladamos.scanner.AppVersionReader
import com.sladamos.scanner.PhoneRelease

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class GitHubReleaseReader(private val appVersionReader: AppVersionReader, private val tagPrefix: String) {

    private val apkExtension = ".apk"
    private val digestPrefix = "sha256:"
    private val secureScheme = "https://"
    private val sha256Pattern = Regex("^[0-9a-f]{64}$")

    fun newestOf(body: String): PhoneRelease? {
        return try {
            val releases = JSONArray(body)
            val phoneReleases = (0 until releases.length()).mapNotNull { index -> releaseOf(releases.getJSONObject(index)) }
            phoneReleases.maxByOrNull { release -> release.version }
        } catch (exception: JSONException) {
            null
        }
    }

    private fun releaseOf(release: JSONObject): PhoneRelease? {
        if (release.optBoolean("draft") || release.optBoolean("prerelease")) {
            return null
        }
        val version = appVersionReader.read(release.optString("tag_name").removePrefix(tagPrefix)) ?: return null
        val assets = release.optJSONArray("assets") ?: return null
        for (index in 0 until assets.length()) {
            val asset = assets.getJSONObject(index)
            val apkUrl = asset.optString("browser_download_url")
            val digest = asset.optString("digest")
            val sha256 = digest.removePrefix(digestPrefix).lowercase()
            if (asset.optString("name").endsWith(apkExtension) &&
                apkUrl.startsWith(secureScheme) &&
                digest.startsWith(digestPrefix) &&
                sha256Pattern.matches(sha256)
            ) {
                return PhoneRelease(version, apkUrl, sha256)
            }
        }
        return null
    }
}
