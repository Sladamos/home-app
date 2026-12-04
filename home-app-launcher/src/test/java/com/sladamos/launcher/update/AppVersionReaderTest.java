package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AppVersionReaderTest {

    private final AppVersionReader appVersionReader = new AppVersionReader();

    @Test
    void readsTheVersionOfAReleaseTagAndOfTheInstalledProgram() {
        assertThat(appVersionReader.read("v1.4.0")).contains(new AppVersion(1, 4, 0));
        assertThat(appVersionReader.read("1.3.1")).contains(new AppVersion(1, 3, 1));
    }

    @Test
    void ignoresWhatIsNotAVersion() {
        assertThat(appVersionReader.read("")).isEmpty();
        assertThat(appVersionReader.read("javafx-final")).isEmpty();
        assertThat(appVersionReader.read("v1.4")).isEmpty();
    }

    @Test
    void knowsATestBuildByItsZeroMajorVersion() {
        assertThat(new AppVersion(0, 0, 12).isTestBuild()).isTrue();
        assertThat(new AppVersion(1, 4, 0).isTestBuild()).isFalse();
    }

    @Test
    void comparesVersionsByTheirNumbersNotByText() {
        assertThat(new AppVersion(1, 10, 0).isNewerThan(new AppVersion(1, 9, 3)))
                .isTrue();
        assertThat(new AppVersion(2, 0, 0).isNewerThan(new AppVersion(1, 99, 99)))
                .isTrue();
        assertThat(new AppVersion(1, 3, 1).isNewerThan(new AppVersion(1, 3, 1))).isFalse();
        assertThat(new AppVersion(1, 3, 0).isNewerThan(new AppVersion(1, 3, 1))).isFalse();
    }
}
