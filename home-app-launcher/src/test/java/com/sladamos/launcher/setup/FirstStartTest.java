package com.sladamos.launcher.setup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.HomeAppFolder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FirstStartTest {

    @TempDir
    private Path folder;

    @Test
    void asksWhereTheLibraryShouldLiveOnlyOnAComputerWithoutHomeApp() throws IOException {
        HomeAppFolder fresh = new HomeAppFolder(folder.resolve("fresh"));
        HomeAppFolder configured = new HomeAppFolder(folder.resolve("configured"));
        HomeAppFolder withLibrary = new HomeAppFolder(folder.resolve("with-library"));
        Files.createDirectories(configured.configFolder());
        Files.createDirectories(withLibrary.dataFolder());

        assertThat(new FirstStart(fresh).needsSetup()).isTrue();
        assertThat(new FirstStart(configured).needsSetup()).isFalse();
        assertThat(new FirstStart(withLibrary).needsSetup()).isFalse();
    }
}
