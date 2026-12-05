package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PhoneReleaseReaderTest {

    private val sha256 = "a".repeat(64)
    private val apkUrl = "https://github.com/Sladamos/home-app/releases/download/v1.5.2/HomeApp-Android-1.5.2.apk"
    private val phoneReleaseReader = PhoneReleaseReader(AppVersionReader())

    @Test
    fun findsThePhoneAppAmongTheReleaseFiles() {
        val release = phoneReleaseReader.releaseOf(release("v1.5.2", "sha256:$sha256"))

        assertThat(release).isEqualTo(PhoneRelease(AppVersion(1, 5, 2), apkUrl, sha256))
    }

    @Test
    fun skipsAReleaseWithoutAChecksumForThePhoneApp() {
        assertThat(phoneReleaseReader.releaseOf(release("v1.5.2", ""))).isNull()
    }

    @Test
    fun skipsAReleaseWithAnUnreadableVersion() {
        assertThat(phoneReleaseReader.releaseOf(release("nightly", "sha256:$sha256"))).isNull()
    }

    @Test
    fun skipsAnythingThatIsNotARelease() {
        assertThat(phoneReleaseReader.releaseOf("{\"message\":\"API rate limit exceeded\"}")).isNull()
        assertThat(phoneReleaseReader.releaseOf("<html>")).isNull()
    }

    private fun release(tag: String, digest: String): String {
        return """
            {
              "tag_name": "$tag",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "HomeApp-1.5.2.msi",
                  "browser_download_url": "https://github.com/Sladamos/home-app/releases/download/v1.5.2/HomeApp-1.5.2.msi",
                  "digest": "sha256:${"b".repeat(64)}"
                },
                {
                  "name": "HomeApp-Android-1.5.2.apk",
                  "browser_download_url": "$apkUrl",
                  "digest": "$digest"
                }
              ]
            }
        """.trimIndent()
    }
}
