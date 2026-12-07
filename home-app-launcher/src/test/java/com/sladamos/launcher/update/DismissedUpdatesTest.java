package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DismissedUpdatesTest {

    private static final AppVersion OFFERED = new AppVersion(2, 1, 0);

    @TempDir
    private Path updatesFolder;

    private DismissedUpdates dismissedUpdates() {
        return new DismissedUpdates(new VersionMemory(updatesFolder.resolve("dismissed.properties")));
    }

    @Test
    void offersAVersionThatWasNeverPutOff() {
        assertThat(dismissedUpdates().isDismissed("books", OFFERED)).isFalse();
    }

    @Test
    void doesNotOfferTheSameVersionAgainAfterLater() {
        dismissedUpdates().dismiss("books", OFFERED);

        assertThat(dismissedUpdates().isDismissed("books", OFFERED)).isTrue();
    }

    @Test
    void offersANewerVersionThanTheOnePutOff() {
        dismissedUpdates().dismiss("books", OFFERED);

        assertThat(dismissedUpdates().isDismissed("books", new AppVersion(2, 2, 0)))
                .isFalse();
    }

    @Test
    void remembersEachPartOfHomeAppOnItsOwn() {
        dismissedUpdates().dismiss("books", OFFERED);

        assertThat(dismissedUpdates().isDismissed("core", OFFERED)).isFalse();
    }
}
