package com.sladamos.scanner.github

import com.sladamos.scanner.AppVersion
import com.sladamos.scanner.AppVersionReader
import com.sladamos.scanner.PhoneRelease

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class GitHubReleaseReaderTest {

    private val sha256 = "a".repeat(64)
    private val gitHubReleaseReader = GitHubReleaseReader(AppVersionReader(), kotlin.collections.listOf("phone-", "books-mobile-"))

    @Test
    fun findsThePhoneAppAmongTheReleaseFiles() {
        val newest = gitHubReleaseReader.newestOf(listOf(phoneRelease("books-mobile-v1.6.0", "1.6.0", "sha256:$sha256")))

        assertThat(newest).isEqualTo(PhoneRelease(AppVersion(1, 6, 0), apkUrl("books-mobile-v1.6.0", "1.6.0"), sha256))
    }

    @Test
    fun readsReleasesUnderTheOldAndTheNewPhoneName() {
        val releases = listOf(
            phoneRelease("books-mobile-v2.4.2", "2.4.2", "sha256:$sha256"),
            phoneRelease("phone-v2.5.0", "2.5.0", "sha256:$sha256"),
        )

        assertThat(gitHubReleaseReader.newestOf(releases)?.version).isEqualTo(AppVersion(2, 5, 0))
    }

    @Test
    fun skipsTagsThatOnlyEndLikeAPhoneRelease() {
        val releases = listOf(phoneRelease("not-phone-v9.0.0", "9.0.0", "sha256:$sha256"))

        assertThat(gitHubReleaseReader.newestOf(releases)).isNull()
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
    fun findsThePreviousAppInTheReleaseOfTheInstalledOne() {
        val releases = listOf(
            releaseWithPrevious("2.0.1", "2.0.0"),
            releaseWithPrevious("2.0.0", "1.8.4"),
            phoneRelease("books-mobile-v1.8.4", "1.8.4", "sha256:$sha256"),
        )

        val previous = gitHubReleaseReader.releaseBefore(AppVersion(2, 0, 0), releases)

        assertThat(previous).isEqualTo(PhoneRelease(AppVersion(1, 8, 4), previousUrl("2.0.0", "1.8.4"), "c".repeat(64)))
    }

    @Test
    fun findsNoPreviousAppWhenTheReleaseHasNone() {
        val releases = listOf(phoneRelease("books-mobile-v1.8.4", "1.8.4", "sha256:$sha256"))

        assertThat(gitHubReleaseReader.releaseBefore(AppVersion(1, 8, 4), releases)).isNull()
        assertThat(gitHubReleaseReader.releaseBefore(AppVersion(2, 0, 0), releases)).isNull()
        assertThat(gitHubReleaseReader.releaseBefore(AppVersion(2, 0, 0), "<html>")).isNull()
    }

    @Test
    fun skipsAPreviousAppWithoutAChecksum() {
        val releases = listOf(releaseWithPrevious("2.0.0", "1.8.4").replace("sha256:${"c".repeat(64)}", ""))

        assertThat(gitHubReleaseReader.releaseBefore(AppVersion(2, 0, 0), releases)).isNull()
    }

    @Test
    fun neverTakesThePreviousAppForTheNewestOne() {
        val newest = gitHubReleaseReader.newestOf(listOf(releaseWithPrevious("2.0.0", "1.8.4")))

        assertThat(newest).isEqualTo(PhoneRelease(AppVersion(2, 0, 0), apkUrl("books-mobile-v2.0.0", "2.0.0"), sha256))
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

    private fun previousUrl(version: String, previous: String): String {
        return "https://github.com/Sladamos/home-app/releases/download/books-mobile-v$version/HomeApp-Android-$previous-previous.bin"
    }

    private fun releaseWithPrevious(version: String, previous: String): String {
        return """
            {
              "tag_name": "books-mobile-v$version",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "HomeApp-Android-$previous-previous.bin",
                  "browser_download_url": "${previousUrl(version, previous)}",
                  "digest": "sha256:${"c".repeat(64)}"
                },
                {
                  "name": "HomeApp-Android-$version.apk",
                  "browser_download_url": "${apkUrl("books-mobile-v$version", version)}",
                  "digest": "sha256:$sha256"
                }
              ]
            }
        """.trimIndent()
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
