package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ApkDownloadTest {

    private val helloSha256 = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824"
    private val apkDownload = ApkDownload()

    @TempDir
    lateinit var folder: File

    @Test
    fun reusesAFileThatWasAlreadyDownloadedWhole() {
        val apk = File(folder, "HomeApp.apk")
        apk.writeText("hello")

        assertThat(apkDownload.isAlreadyDownloaded(releaseWith(helloSha256), apk)).isTrue()
    }

    @Test
    fun downloadsAgainWhenTheFileDiffersOrIsMissing() {
        val apk = File(folder, "HomeApp.apk")

        assertThat(apkDownload.isAlreadyDownloaded(releaseWith(helloSha256), apk)).isFalse()
        apk.writeText("hell")
        assertThat(apkDownload.isAlreadyDownloaded(releaseWith(helloSha256), apk)).isFalse()
    }

    private fun releaseWith(sha256: String): PhoneRelease {
        return PhoneRelease(AppVersion(1, 5, 2), "https://github.com/Sladamos/home-app/HomeApp.apk", sha256)
    }
}
