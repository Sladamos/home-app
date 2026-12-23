package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.update.AppVersion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleShelfTest {

    private static final AppVersion CORE_2_0 = new AppVersion(2, 0, 0);

    @TempDir
    private Path bundled;

    @TempDir
    private Path installed;

    @Test
    void findsTheModulesBundledWithHomeApp() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::id).containsExactly("books");
    }

    @Test
    void prefersTheNewestVersionOfAModule() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");
        describeModule(installed.resolve("books/2.1.0"), "id=books\nversion=2.1.0\nrequires-core=2.0.0\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::version).containsExactly(new AppVersion(2, 1, 0));
    }

    @Test
    void skipsAVersionMarkedAsRejected() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");
        describeModule(installed.resolve("books/2.1.0"), "id=books\nversion=2.1.0\nrequires-core=2.0.0\n");
        Files.createFile(installed.resolve("books/2.1.0/rejected"));

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::version).containsExactly(new AppVersion(2, 0, 0));
    }

    @Test
    void skipsAVersionThatNeedsANewerCore() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");
        describeModule(installed.resolve("books/2.1.0"), "id=books\nversion=2.1.0\nrequires-core=2.3.0\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::version).containsExactly(new AppVersion(2, 0, 0));
    }

    @Test
    void letsATestBuildOfTheCoreUseAnyModule() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(new AppVersion(0, 0, 41)));

        assertThat(modules).extracting(ModulePackage::id).containsExactly("books");
    }

    @Test
    void listsEveryModuleOnce() throws IOException {
        describeModule(bundled.resolve("finance"), "id=finance\nversion=1.0.0\nrequires-core=2.0.0\n");
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::id).containsExactly("books", "finance");
    }

    @Test
    void skipsAModuleWithAnIncompleteDescription() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=two\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).isEmpty();
    }

    @Test
    void skipsAVersionThatWasRejectedOrIsStillBeingUnpacked() throws IOException {
        describeModule(bundled.resolve("books"), "id=books\nversion=2.0.0\nrequires-core=2.0.0\n");
        describeModule(installed.resolve("books/2.2.0.rejected"), "id=books\nversion=2.2.0\nrequires-core=2.0.0\n");
        describeModule(installed.resolve("books/2.3.0.partial"), "id=books\nversion=2.3.0\nrequires-core=2.0.0\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::version).containsExactly(new AppVersion(2, 0, 0));
    }

    @Test
    void readsTheNamesOfAModule() throws IOException {
        describeModule(
                bundled.resolve("books"),
                "id=books\nversion=2.0.0\nrequires-core=2.0.0\nname.pl=Biblioteka\nname.en=Library\n");

        List<ModulePackage> modules = shelf().modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).extracting(ModulePackage::names).containsExactly(new ModuleNames("Biblioteka", "Library"));
    }

    @Test
    void findsNothingWhenThereIsNoModulesFolder() {
        ModuleShelf shelf = new ModuleShelf(List.of(installed.resolve("missing")));

        List<ModulePackage> modules = shelf.modulesFor(Optional.of(CORE_2_0));

        assertThat(modules).isEmpty();
    }

    private ModuleShelf shelf() {
        return new ModuleShelf(List.of(bundled, installed));
    }

    private void describeModule(Path folder, String description) throws IOException {
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("module.properties"), description);
    }
}
