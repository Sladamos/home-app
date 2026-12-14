package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AppVersionReaderTest {

    private val appVersionReader = AppVersionReader()

    @Test
    fun readsReleaseTagsAndInstalledVersions() {
        assertThat(appVersionReader.read("v1.5.1")).isEqualTo(AppVersion(1, 5, 1))
        assertThat(appVersionReader.read("1.10.0")).isEqualTo(AppVersion(1, 10, 0))
    }

    @Test
    fun ignoresTextThatIsNotAVersion() {
        assertThat(appVersionReader.read("latest")).isNull()
        assertThat(appVersionReader.read("1.5")).isNull()
    }

    @Test
    fun comparesVersionsPartByPart() {
        assertThat(AppVersion(1, 10, 0).isNewerThan(AppVersion(1, 9, 9))).isTrue()
        assertThat(AppVersion(1, 5, 1).isNewerThan(AppVersion(1, 5, 1))).isFalse()
        assertThat(AppVersion(0, 0, 25).isTestBuild()).isTrue()
    }

    @Test
    fun givesEveryVersionTheCodeThatAndroidCompares() {
        assertThat(AppVersion(1, 8, 4).code()).isEqualTo(10804)
        assertThat(AppVersion(2, 0, 0).code()).isEqualTo(20000)
    }
}
