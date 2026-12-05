package com.sladamos.scanner.github

import com.sladamos.scanner.AppVersion
import com.sladamos.scanner.AppVersionReader
import com.sladamos.scanner.PhoneRelease

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class GitHubReleaseReaderTest {

    private val sha256 = "a".repeat(64)
    private val gitHubReleaseReader = GitHubReleaseReader(AppVersionReader(), "books-mobile-")

    @Test
    fun findsThePhoneAppAmongTheReleaseFiles() {
        val newest = gitHubReleaseReader.newestOf(listOf(phoneRelease("books-mobile-v1.6.0", "1.6.0", "sha256:$sha256")))

        assertThat(newest).isEqualTo(PhoneRelease(AppVersion(1, 6, 0), apkUrl("books-mobile-v1.6.0", "1.6.0"), sha256))
    }

    @Test
    fun picksTheNewestPhoneReleaseAndSkipsDesktopReleases() {
        val releases = listOf(
            desktopRelease("books-pc-v1.8.0", "1.8.0"),
            phoneRelease("books-mobile-v1.6.0", "1.6.0", "sha256:$sha256"),
            phoneRelease("v1.5.5", "1.5.5", "sha256:$sha256"),
        )

        assertThat(gitHubReleaseReader.newestOf(releases)?.version).isEqualTo(AppVersion(1, 6, 0))
    }

    @Test
    fun readsTheOldKindOfTagWithBothApps() {
        val newest = gitHubReleaseReader.newestOf(listOf(phoneRelease("v1.5.5", "1.5.5", "sha256:$sha256")))

        assertThat(newest?.version).isEqualTo(AppVersion(1, 5, 5))
    }

    @Test
    fun skipsTestBuildsAndDrafts() {
        val releases = listOf(
            phoneRelease("books-mobile-v1.5.5", "1.5.5", "sha256:$sha256"),
            phoneRelease("books-mobile-v0.0.40", "0.0.40", "sha256:$sha256").replace("\"prerelease\": false", "\"prerelease\": true"),
            phoneRelease("books-mobile-v1.9.0", "1.9.0", "sha256:$sha256").replace("\"draft\": false", "\"draft\": true"),
        )

        assertThat(gitHubReleaseReader.newestOf(releases)?.version).isEqualTo(AppVersion(1, 5, 5))
    }

    @Test
    fun skipsAReleaseWithoutAChecksumForThePhoneApp() {
        assertThat(gitHubReleaseReader.newestOf(listOf(phoneRelease("books-mobile-v1.6.0", "1.6.0", "")))).isNull()
    }

    @Test
    fun skipsAReleaseWithAnUnreadableVersion() {
        assertThat(gitHubReleaseReader.newestOf(listOf(phoneRelease("nightly", "1.6.0", "sha256:$sha256")))).isNull()
    }

    @Test
    fun skipsAnythingThatIsNotAListOfReleases() {
        assertThat(gitHubReleaseReader.newestOf("{\"message\":\"API rate limit exceeded\"}")).isNull()
        assertThat(gitHubReleaseReader.newestOf("<html>")).isNull()
    }

    private fun listOf(vararg releases: String): String {
        return releases.joinToString(separator = ",", prefix = "[", postfix = "]")
    }

    private fun apkUrl(tag: String, version: String): String {
        return "https://github.com/Sladamos/home-app/releases/download/$tag/HomeApp-Android-$version.apk"
    }

    private fun phoneRelease(tag: String, version: String, digest: String): String {
        return """
            {
              "tag_name": "$tag",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "HomeApp-Android-$version.apk",
                  "browser_download_url": "${apkUrl(tag, version)}",
                  "digest": "$digest"
                }
              ]
            }
        """.trimIndent()
    }

    private fun desktopRelease(tag: String, version: String): String {
        return """
            {
              "tag_name": "$tag",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "HomeApp-$version.msi",
                  "browser_download_url": "https://github.com/Sladamos/home-app/releases/download/$tag/HomeApp-$version.msi",
                  "digest": "sha256:${"b".repeat(64)}"
                }
              ]
            }
        """.trimIndent()
    }
}
