package com.sladamos.scanner

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GitHubReleases(private val phoneReleaseReader: PhoneReleaseReader) {

    private val latestRelease = "https://api.github.com/repos/Sladamos/home-app/releases/latest"
    private val userAgent = "HomeApp-updater"
    private val timeoutMillis = 15_000
    private val ok = 200

    fun latest(): PhoneRelease? {
        val connection = URL(latestRelease).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", userAgent)
            if (connection.responseCode != ok) {
                return null
            }
            val body = connection.inputStream.use { input -> input.readBytes().toString(Charsets.UTF_8) }
            phoneReleaseReader.releaseOf(body)
        } catch (exception: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
