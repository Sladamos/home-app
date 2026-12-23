package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import com.sladamos.launcher.update.module.ModuleRelease;
import com.sladamos.launcher.update.module.ModuleReleaseFiles;
import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpdatePriorityTest {

    private static final boolean AUTOMATIC = true;
    private static final boolean ON_REQUEST = false;
    private static final AppVersion CORE_2_1 = new AppVersion(2, 1, 0);
    private static final AppVersion CORE_2_2 = new AppVersion(2, 2, 0);
    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final Duration TWO_DAYS = Duration.ofDays(2);
    private static final Instant LONG_AGO = NOW.minus(Duration.ofDays(30));
    private static final Instant TODAY = NOW.minus(Duration.ofHours(3));

    @TempDir
    private Path updatesFolder;

    private DismissedUpdates dismissedUpdates() {
        return new DismissedUpdates(new VersionMemory(updatesFolder.resolve("put-off.properties")));
    }

    private UpdatePriority priority() {
        return new UpdatePriority(dismissedUpdates(), new ReleaseWave(TWO_DAYS, CLOCK));
    }

    @Test
    void offersNothingWhenEverythingIsUpToDate() {
        ChosenUpdate chosen = priority().choose(new UpdateCandidates(Optional.empty(), List.of()), AUTOMATIC);

        assertThat(chosen.coreRelease()).isEmpty();
        assertThat(chosen.moduleUpdates()).isEmpty();
        assertThat(chosen.isEmpty()).isTrue();
    }

    @Test
    void offersTheCoreAndEveryNewerModuleTogether() {
        AvailableModuleUpdate library = module("books", 2);
        AvailableModuleUpdate finance = module("finance", 1);
        UpdateCandidates candidates = new UpdateCandidates(Optional.of(core(CORE_2_1)), List.of(library, finance));

        ChosenUpdate chosen = priority().choose(candidates, AUTOMATIC);

        assertThat(chosen.coreRelease()).map(PublishedRelease::version).contains(CORE_2_1);
        assertThat(chosen.moduleUpdates()).containsExactly(library, finance);
        assertThat(chosen.isEmpty()).isFalse();
    }

    @Test
    void offersAModuleWhenOnlyAModuleIsNewer() {
        AvailableModuleUpdate library = module("books", 2);

        ChosenUpdate chosen = priority().choose(new UpdateCandidates(Optional.empty(), List.of(library)), AUTOMATIC);

        assertThat(chosen.moduleUpdates()).containsExactly(library);
    }

    @Test
    void doesNotOfferACoreVersionPutOffWithLater() {
        dismissedUpdates().dismiss("core", CORE_2_1);

        ChosenUpdate chosen =
                priority().choose(new UpdateCandidates(Optional.of(core(CORE_2_1)), List.of()), AUTOMATIC);

        assertThat(chosen.coreRelease()).isEmpty();
    }

    @Test
    void offersTheModuleWhenTheCoreVersionWasPutOff() {
        dismissedUpdates().dismiss("core", CORE_2_1);
        AvailableModuleUpdate library = module("books", 2);

        ChosenUpdate chosen =
                priority().choose(new UpdateCandidates(Optional.of(core(CORE_2_1)), List.of(library)), AUTOMATIC);

        assertThat(chosen.coreRelease()).isEmpty();
        assertThat(chosen.moduleUpdates()).containsExactly(library);
    }

    @Test
    void offersACoreVersionNewerThanTheOnePutOff() {
        dismissedUpdates().dismiss("core", CORE_2_1);

        ChosenUpdate chosen =
                priority().choose(new UpdateCandidates(Optional.of(core(CORE_2_2)), List.of()), AUTOMATIC);

        assertThat(chosen.coreRelease()).map(PublishedRelease::version).contains(CORE_2_2);
    }

    @Test
    void showsAPutOffVersionWhenAskedFromTheHamsterMenu() {
        dismissedUpdates().dismiss("core", CORE_2_1);

        ChosenUpdate chosen =
                priority().choose(new UpdateCandidates(Optional.of(core(CORE_2_1)), List.of()), ON_REQUEST);

        assertThat(chosen.coreRelease()).map(PublishedRelease::version).contains(CORE_2_1);
    }

    @Test
    void skipsAPutOffModuleAndOffersTheOthers() {
        AvailableModuleUpdate library = module("books", 2);
        AvailableModuleUpdate finance = module("finance", 2);
        dismissedUpdates().dismiss("books", library.release().version());

        ChosenUpdate chosen =
                priority().choose(new UpdateCandidates(Optional.empty(), List.of(library, finance)), AUTOMATIC);

        assertThat(chosen.moduleUpdates()).containsExactly(finance);
    }

    @Test
    void offersNothingWhenTheOnlyModuleUpdateWasPutOff() {
        AvailableModuleUpdate library = module("books", 2);
        dismissedUpdates().dismiss("books", library.release().version());

        ChosenUpdate chosen = priority().choose(new UpdateCandidates(Optional.empty(), List.of(library)), AUTOMATIC);

        assertThat(chosen.moduleUpdates()).isEmpty();
    }

    @Test
    void showsAPutOffModuleWhenAskedFromTheHamsterMenu() {
        AvailableModuleUpdate library = module("books", 2);
        dismissedUpdates().dismiss("books", library.release().version());

        ChosenUpdate chosen = priority().choose(new UpdateCandidates(Optional.empty(), List.of(library)), ON_REQUEST);

        assertThat(chosen.moduleUpdates()).containsExactly(library);
    }

    @Test
    void countsTheSizeOfEveryChosenPart() {
        UpdateCandidates candidates =
                new UpdateCandidates(Optional.of(core(CORE_2_1)), List.of(module("books", 2), module("finance", 1)));

        ChosenUpdate chosen = priority().choose(candidates, AUTOMATIC);

        assertThat(chosen.totalBytes()).isEqualTo(3L);
    }

    @Test
    void waitsWithAReleasePublishedToday() {
        AvailableModuleUpdate finance = module("finance", new AppVersion(2, 5, 0), TODAY);
        UpdateCandidates candidates = new UpdateCandidates(Optional.of(core(CORE_2_2, TODAY)), List.of(finance));

        ChosenUpdate chosen = priority().choose(candidates, AUTOMATIC);

        assertThat(chosen.isEmpty()).isTrue();
    }

    @Test
    void offersAReleaseOnceTheWaitIsOver() {
        Instant twoDaysAgo = NOW.minus(TWO_DAYS);
        AvailableModuleUpdate finance = module("finance", new AppVersion(2, 5, 0), twoDaysAgo);
        UpdateCandidates candidates = new UpdateCandidates(Optional.of(core(CORE_2_2, twoDaysAgo)), List.of(finance));

        ChosenUpdate chosen = priority().choose(candidates, AUTOMATIC);

        assertThat(chosen.coreRelease()).map(PublishedRelease::version).contains(CORE_2_2);
        assertThat(chosen.moduleUpdates()).containsExactly(finance);
    }

    @Test
    void waitsOnlyWithTheFreshPartsOfAnUpdate() {
        AvailableModuleUpdate books = module("books", 2);
        AvailableModuleUpdate finance = module("finance", new AppVersion(2, 5, 0), TODAY);
        UpdateCandidates candidates = new UpdateCandidates(Optional.of(core(CORE_2_2, TODAY)), List.of(books, finance));

        ChosenUpdate chosen = priority().choose(candidates, AUTOMATIC);

        assertThat(chosen.coreRelease()).isEmpty();
        assertThat(chosen.moduleUpdates()).containsExactly(books);
    }

    @Test
    void showsAReleasePublishedTodayWhenAskedForUpdates() {
        AvailableModuleUpdate finance = module("finance", new AppVersion(2, 5, 0), TODAY);
        UpdateCandidates candidates = new UpdateCandidates(Optional.of(core(CORE_2_2, TODAY)), List.of(finance));

        ChosenUpdate chosen = priority().choose(candidates, ON_REQUEST);

        assertThat(chosen.coreRelease()).map(PublishedRelease::version).contains(CORE_2_2);
        assertThat(chosen.moduleUpdates()).containsExactly(finance);
    }

    @Test
    void offersAReleaseAtOnceWithoutAWait() {
        UpdatePriority withoutWait = new UpdatePriority(dismissedUpdates(), new ReleaseWave(Duration.ZERO, CLOCK));
        UpdateCandidates candidates = new UpdateCandidates(Optional.of(core(CORE_2_2, NOW)), List.of());

        ChosenUpdate chosen = withoutWait.choose(candidates, AUTOMATIC);

        assertThat(chosen.coreRelease()).map(PublishedRelease::version).contains(CORE_2_2);
    }

    private PublishedRelease core(AppVersion version) {
        return core(version, LONG_AGO);
    }

    private PublishedRelease core(AppVersion version, Instant published) {
        ReleaseInstaller installer = new ReleaseInstaller(
                "HomeApp-" + version.text() + ".msi", URI.create("https://example.org/HomeApp.msi"), 1L, "aa");
        URI page = URI.create("https://example.org/release");
        return new PublishedRelease(version, page, installer, Optional.empty(), published);
    }

    private AvailableModuleUpdate module(String id, int newMinor) {
        return module(id, new AppVersion(2, newMinor, 0), LONG_AGO);
    }

    private AvailableModuleUpdate module(String id, AppVersion newVersion, Instant published) {
        AppVersion installedVersion = new AppVersion(2, 0, 0);
        ModuleNames names = new ModuleNames(id, id);
        ModulePackage installed = new ModulePackage(names, id, installedVersion, installedVersion, Path.of(id));
        ReleaseInstaller packageFile = new ReleaseInstaller(
                "HomeApp-" + id + ".zip", URI.create("https://example.org/" + id + ".zip"), 1L, "bb");
        URI signature = URI.create("https://example.org/" + id + ".zip.sig");
        ModuleReleaseFiles releaseFiles = new ModuleReleaseFiles(signature, Optional.empty(), Optional.empty());
        ModuleRelease release = new ModuleRelease(id, newVersion, packageFile, releaseFiles, published);
        return new AvailableModuleUpdate(installed, release);
    }
}
