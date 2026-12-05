package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UpdateSettingsReaderTest {

    private final UpdateSettingsReader updateSettingsReader = new UpdateSettingsReader();

    @Test
    void readsWhereTheComputerAppLooksForItsReleases() {
        UpdateSettings updateSettings = updateSettingsReader.read();

        ReleaseSource releaseSource = updateSettings.releaseSource();
        assertThat(releaseSource.releases()).hasScheme("https");
        assertThat(releaseSource.tagPrefix()).isEqualTo("books-pc-");
        assertThat(updateSettings.signerThumbprint()).matches("[0-9A-F]{40}");
    }
}
