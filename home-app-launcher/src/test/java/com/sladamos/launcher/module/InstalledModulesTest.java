package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.update.module.ModuleVersions;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InstalledModulesTest {

    @TempDir
    private Path application;

    @TempDir
    private Path homeAppFolder;

    @BeforeEach
    void bundleTwoModules() throws IOException {
        describe(application.resolve("app/modules/books"), "books");
        describe(application.resolve("app/modules/finance"), "finance");
    }

    @Test
    void loadsEveryModuleWhenNothingWasChosen() {
        ModuleVersions moduleVersions = new InstalledModules().find(search());

        assertThat(moduleVersions.loaded()).extracting(ModulePackage::id).containsExactly("books", "finance");
    }

    @Test
    void loadsOnlyTheChosenModules() {
        chosenModules().remember(Set.of("finance"));

        ModuleVersions moduleVersions = new InstalledModules().find(search());

        assertThat(moduleVersions.loaded()).extracting(ModulePackage::id).containsExactly("finance");
    }

    @Test
    void stillKnowsAboutModulesThatAreNotChosen() {
        chosenModules().remember(Set.of("finance"));

        ModuleVersions moduleVersions = new InstalledModules().find(search());

        assertThat(moduleVersions.available()).extracting(ModulePackage::id).contains("books", "finance");
    }

    @Test
    void loadsEveryModuleWhenNoneOfTheChosenOnesIsThere() {
        chosenModules().remember(Set.of("garden"));

        ModuleVersions moduleVersions = new InstalledModules().find(search());

        assertThat(moduleVersions.loaded()).extracting(ModulePackage::id).containsExactly("books", "finance");
    }

    @Test
    void skipsAChosenModuleThatIsNotThereButLoadsTheOthers() {
        chosenModules().remember(Set.of("garden", "finance"));

        ModuleVersions moduleVersions = new InstalledModules().find(search());

        assertThat(moduleVersions.loaded()).extracting(ModulePackage::id).containsExactly("finance");
    }

    private ModuleSearch search() {
        String executable = application.resolve("HomeApp.exe").toString();
        ModulePlaces modulePlaces = new ModulePlaces(homeAppFolder.resolve("modules"), chosenFile());
        return new ModuleSearch(executable, "2.0.0", modulePlaces);
    }

    private ChosenModules chosenModules() {
        return new ChosenModules(chosenFile());
    }

    private Path chosenFile() {
        return homeAppFolder.resolve("modules/chosen.properties");
    }

    private void describe(Path folder, String id) throws IOException {
        Files.createDirectories(folder);
        String description = "id=" + id + "\nversion=2.0.0\nrequires-core=2.0.0\n";
        Files.writeString(folder.resolve("module.properties"), description, StandardCharsets.UTF_8);
    }
}
