package com.sladamos.scanner.github

import com.sladamos.scanner.PhoneRelease
import com.sladamos.scanner.ReleaseCatalog
import com.sladamos.scanner.ReleaseSource
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GitHubReleaseCatalog(
    private val releaseSource: ReleaseSource,
    private val gitHubReleaseReader: GitHubReleaseReader,
) : ReleaseCatalog {

    private val userAgent = "HomeApp-updater"
    private val timeoutMillis = 15_000
    private val ok = 200

    override fun newestRelease(): PhoneRelease? {
        val connection = URL(releaseSource.releasesUrl).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", userAgent)
            if (connection.responseCode != ok) {
                return null
            }
            val body = connection.inputStream.use { input -> input.readBytes().toString(Charsets.UTF_8) }
            gitHubReleaseReader.newestOf(body)
        } catch (exception: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
