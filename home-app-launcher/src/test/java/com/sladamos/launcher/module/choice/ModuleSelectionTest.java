package com.sladamos.launcher.module.choice;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.module.ModuleDescription;
import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ReleaseInstaller;
import com.sladamos.launcher.update.module.ModuleRelease;
import com.sladamos.launcher.update.module.ModuleReleaseFiles;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ModuleSelectionTest {

    private static final AppVersion VERSION = new AppVersion(2, 0, 0);
    private static final long FINANCE_BYTES = 8_000_000L;

    private final ModuleOption library = option("books", true, true);
    private final ModuleOption finance = option("finance", false, true);
    private final ModuleOption orchard = option("orchard", false, false);

    private final ModuleSelection moduleSelection = new ModuleSelection(List.of(library, finance, orchard));

    @Test
    void startsWithTheModulesChosenBefore() {
        assertThat(moduleSelection.isChecked("books")).isTrue();
        assertThat(moduleSelection.isChecked("finance")).isFalse();
        assertThat(moduleSelection.hasChanges()).isFalse();
        assertThat(moduleSelection.checkedOptions()).containsExactly(library);
    }

    @Test
    void addsAModule() {
        moduleSelection.check("finance", true);

        assertThat(moduleSelection.checkedOptions()).containsExactly(library, finance);
        assertThat(moduleSelection.hasChanges()).isTrue();
    }

    @Test
    void hasNoChangesAfterUndoingThem() {
        moduleSelection.check("finance", true);
        moduleSelection.check("finance", false);

        assertThat(moduleSelection.hasChanges()).isFalse();
    }

    @Test
    void keepsTheLastCheckedModuleChecked() {
        moduleSelection.check("books", false);

        assertThat(moduleSelection.isChecked("books")).isTrue();
        assertThat(moduleSelection.canBeSaved()).isTrue();
        assertThat(moduleSelection.hasChanges()).isFalse();
    }

    @Test
    void unchecksAModuleWhileAnotherStaysChecked() {
        moduleSelection.check("finance", true);

        moduleSelection.check("books", false);

        assertThat(moduleSelection.checkedOptions()).containsExactly(finance);
    }

    @Test
    void cannotBeSavedWhenNothingWasCheckedToBeginWith() {
        ModuleSelection nothingChosen = new ModuleSelection(List.of(finance));

        assertThat(nothingChosen.canBeSaved()).isFalse();
    }

    @Test
    void canBeSavedWithAtLeastOneModule() {
        assertThat(moduleSelection.canBeSaved()).isTrue();
    }

    @Test
    void ignoresAModuleThatCannotBeInstalled() {
        moduleSelection.check("orchard", true);

        assertThat(moduleSelection.isChecked("orchard")).isFalse();
        assertThat(moduleSelection.hasChanges()).isFalse();
    }

    @Test
    void ignoresAnUnknownModule() {
        moduleSelection.check("garden", true);

        assertThat(moduleSelection.checkedOptions()).containsExactly(library);
    }

    @Test
    void needsDownloadsOnlyForCheckedModulesThatAreNotInstalled() {
        assertThat(moduleSelection.downloadBytes()).isZero();

        moduleSelection.check("finance", true);

        assertThat(moduleSelection.downloadBytes()).isEqualTo(FINANCE_BYTES);
    }

    private ModuleOption option(String id, boolean installed, boolean available) {
        ModuleDescription description = new ModuleDescription(id, VERSION, VERSION, new ModuleNames(id, id));
        Optional<AppVersion> installedVersion = installed ? Optional.of(VERSION) : Optional.empty();
        Optional<ModuleRelease> release = installed ? Optional.empty() : Optional.of(release(id));
        return new ModuleOption(description, installedVersion, release, installed, available);
    }

    private ModuleRelease release(String id) {
        URI address = URI.create("https://example.org/" + id + ".zip");
        ReleaseInstaller packageFile = new ReleaseInstaller(id + ".zip", address, FINANCE_BYTES, "aa");
        ModuleReleaseFiles releaseFiles = new ModuleReleaseFiles(address, Optional.empty(), Optional.empty());
        return new ModuleRelease(id, VERSION, packageFile, releaseFiles, Instant.EPOCH);
    }
}
