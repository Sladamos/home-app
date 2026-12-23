package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UpdateCheckTest {

    private final PublishedRelease release160 = new PublishedRelease(
            new AppVersion(1, 6, 0),
            URI.create("https://releases.example/1.6.0"),
            new ReleaseInstaller(
                    "HomeApp-1.6.0.msi", URI.create("https://releases.example/HomeApp-1.6.0.msi"), 1L, "ab"),
            Optional.empty(),
            Instant.EPOCH);

    private UpdateCheck checkWith(AppVersion installedVersion) {
        ReleaseCatalog releaseCatalog = () -> Optional.of(release160);
        return new UpdateCheck(releaseCatalog, installedVersion);
    }

    @Test
    void offersTheNewestReleaseWhenItIsNewerThanTheInstalledVersion() {
        UpdateCheck updateCheck = checkWith(new AppVersion(1, 5, 5));

        assertThat(updateCheck.newerRelease()).contains(release160);
    }

    @Test
    void offersNothingWhenTheInstalledVersionIsTheNewest() {
        UpdateCheck updateCheck = checkWith(new AppVersion(1, 6, 0));

        assertThat(updateCheck.newerRelease()).isEmpty();
    }

    @Test
    void offersNothingWhenNoReleaseIsKnown() {
        UpdateCheck updateCheck = new UpdateCheck(Optional::empty, new AppVersion(1, 5, 5));

        assertThat(updateCheck.newerRelease()).isEmpty();
    }
}
