package com.sladamos.launcher.update.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.AppVersion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleRollbackTest {

    private static final ModuleNames LIBRARY = new ModuleNames("Biblioteka", "Library");
    private static final AppVersion CORE = new AppVersion(2, 0, 0);

    @TempDir
    private Path modulesFolder;

    @Test
    void goesBackFromAVersionThatHasNotStartedYet() throws IOException {
        ModulePackage bundled = module("2.0.0", false);
        ModulePackage untried = module("2.1.0", true);
        ModuleRollback moduleRollback =
                new ModuleRollback(new ModuleVersions(List.of(untried), List.of(bundled, untried)));

        Optional<ModuleStep> stepBack = moduleRollback.stepBack();

        assertThat(stepBack).contains(new ModuleStep(untried, bundled));
    }

    @Test
    void keepsAVersionThatAlreadyStarted() throws IOException {
        ModulePackage bundled = module("2.0.0", false);
        ModulePackage started = module("2.1.0", false);
        ModuleRollback moduleRollback =
                new ModuleRollback(new ModuleVersions(List.of(started), List.of(bundled, started)));

        assertThat(moduleRollback.stepBack()).isEmpty();
    }

    @Test
    void cannotGoBackWithoutAnEarlierVersion() throws IOException {
        ModulePackage untried = module("2.1.0", true);
        ModuleRollback moduleRollback = new ModuleRollback(new ModuleVersions(List.of(untried), List.of(untried)));

        assertThat(moduleRollback.stepBack()).isEmpty();
    }

    @Test
    void setsTheRejectedVersionAside() throws IOException {
        ModulePackage bundled = module("2.0.0", false);
        ModulePackage untried = module("2.1.0", true);
        ModuleRollback moduleRollback =
                new ModuleRollback(new ModuleVersions(List.of(untried), List.of(bundled, untried)));

        moduleRollback.rejectAndStepBack(new ModuleStep(untried, bundled));

        assertThat(modulesFolder.resolve("books/2.1.0")).doesNotExist();
        assertThat(modulesFolder.resolve("books/2.1.0.rejected")).exists();
    }

    @Test
    void trustsAVersionOnceHomeAppStartedWithIt() throws IOException {
        ModulePackage bundled = module("2.0.0", false);
        ModulePackage untried = module("2.1.0", true);
        ModuleRollback moduleRollback =
                new ModuleRollback(new ModuleVersions(List.of(untried), List.of(bundled, untried)));

        moduleRollback.confirmStart();

        assertThat(moduleRollback.stepBack()).isEmpty();
    }

    private ModulePackage module(String version, boolean untried) throws IOException {
        Path folder = modulesFolder.resolve("books").resolve(version);
        Files.createDirectories(folder);
        if (untried) {
            Files.createFile(folder.resolve(ModuleUnpacking.UNTRIED_MARK));
        }
        String[] parts = version.split("\\.");
        AppVersion appVersion =
                new AppVersion(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        return new ModulePackage(LIBRARY, "books", appVersion, CORE, folder);
    }
}
