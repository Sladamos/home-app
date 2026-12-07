package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SeenVersionsTest {

    private static final AppVersion EARLIER = new AppVersion(2, 0, 0);
    private static final AppVersion CURRENT = new AppVersion(2, 1, 0);

    @TempDir
    private Path updatesFolder;

    private SeenVersions seenVersions() {
        return new SeenVersions(new VersionMemory(updatesFolder.resolve("seen.properties")));
    }

    @Test
    void tellsAboutAVersionNewerThanAtTheLastStart() {
        seenVersions().see("books", EARLIER);

        assertThat(seenVersions().isNewSinceLastStart("books", CURRENT)).isTrue();
    }

    @Test
    void tellsOnlyOnce() {
        seenVersions().see("books", EARLIER);
        seenVersions().see("books", CURRENT);

        assertThat(seenVersions().isNewSinceLastStart("books", CURRENT)).isFalse();
    }

    @Test
    void staysQuietOnTheFirstStartEver() {
        assertThat(seenVersions().isNewSinceLastStart("books", CURRENT)).isFalse();
    }
}
