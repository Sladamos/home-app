package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.module.ModuleDownload;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleRollback;
import com.sladamos.launcher.update.module.ModuleSignature;
import com.sladamos.launcher.update.module.ModuleSources;
import com.sladamos.launcher.update.module.ModuleUnpacking;
import com.sladamos.launcher.update.module.ModuleUpdateCheck;
import com.sladamos.launcher.update.module.ModuleUpdates;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HomeAppUpdatesTest {

    private static final Locale POLISH = Locale.of("pl", "PL");
    private static final ModuleNames LIBRARY = new ModuleNames("Biblioteka", "Library");
    private static final AppVersion CORE_2_0 = new AppVersion(2, 0, 0);
    private static final AppVersion CORE_2_1 = new AppVersion(2, 1, 0);
    private static final AppVersion BOOKS_2_0 = new AppVersion(2, 0, 0);
    private static final AppVersion BOOKS_2_1 = new AppVersion(2, 1, 0);
    private static final String LIBRARY_NOTES = "{\"changes\":[{\"pl\":\"Filtr gatunków\",\"en\":\"Genre filter\"}]}";
    private static final String CORE_NOTES = "{\"changes\":[{\"pl\":\"Nowe okno\",\"en\":\"New window\"}]}";

    @TempDir
    private Path homeAppFolder;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final AtomicInteger restarts = new AtomicInteger();

    @Test
    void tellsOnceThatTheLastUpdateHadToStayOnTheWorkingVersion() throws IOException {
        Files.createDirectories(updatesFolder());
        Files.writeString(updatesFolder().resolve("update-result.txt"), "failed 1603\r\n");
        Updates updates = updates(CORE_2_0, List.of(), List.of());

        assertThat(updates.lastInstallation()).isEqualTo(InstallationOutcome.FAILED);
        assertThat(updates.lastInstallation()).isEqualTo(InstallationOutcome.NONE);
    }

    @Test
    void staysQuietOnTheFirstStartEver() throws IOException {
        ModulePackage library = module(BOOKS_2_1, false);

        List<FreshUpdate> freshUpdates =
                updates(CORE_2_0, List.of(library), List.of(library)).freshUpdates();

        assertThat(freshUpdates).isEmpty();
    }

    @Test
    void tellsAboutAModuleUpdatedSinceTheLastStart() throws IOException {
        ModulePackage before = module(BOOKS_2_0, false);
        updates(CORE_2_0, List.of(before), List.of(before)).freshUpdates();
        ModulePackage after = module(BOOKS_2_1, false);
        Files.writeString(after.notesFile(), LIBRARY_NOTES);

        List<FreshUpdate> freshUpdates =
                updates(CORE_2_0, List.of(after), List.of(after)).freshUpdates();

        assertThat(freshUpdates).containsExactly(new FreshUpdate("Biblioteka", BOOKS_2_1, List.of("Filtr gatunków")));
    }

    @Test
    void tellsAboutAnUpdateOnlyOnce() throws IOException {
        ModulePackage before = module(BOOKS_2_0, false);
        updates(CORE_2_0, List.of(before), List.of(before)).freshUpdates();
        ModulePackage after = module(BOOKS_2_1, false);
        updates(CORE_2_0, List.of(after), List.of(after)).freshUpdates();

        List<FreshUpdate> freshUpdates =
                updates(CORE_2_0, List.of(after), List.of(after)).freshUpdates();

        assertThat(freshUpdates).isEmpty();
    }

    @Test
    void tellsAboutANewerCoreWithItsNotes() throws IOException {
        updates(CORE_2_0, List.of(), List.of()).freshUpdates();
        Files.writeString(coreNotesFile(), CORE_NOTES);

        List<FreshUpdate> freshUpdates = updates(CORE_2_1, List.of(), List.of()).freshUpdates();

        assertThat(freshUpdates).containsExactly(new FreshUpdate("HomeApp", CORE_2_1, List.of("Nowe okno")));
    }

    @Test
    void tellsAboutANewerCoreEvenWithoutNotes() {
        updates(CORE_2_0, List.of(), List.of()).freshUpdates();

        List<FreshUpdate> freshUpdates = updates(CORE_2_1, List.of(), List.of()).freshUpdates();

        assertThat(freshUpdates).containsExactly(new FreshUpdate("HomeApp", CORE_2_1, List.of()));
    }

    @Test
    void tellsAboutTheCoreOnTheFirstStartAfterAnOlderHomeApp() throws IOException {
        Files.writeString(coreNotesFile(), CORE_NOTES);
        ModulePackage library = module(BOOKS_2_0, false);

        List<FreshUpdate> freshUpdates = updates(
                        CORE_2_0, List.of(library), List.of(library), InstallationHistory.EARLIER)
                .freshUpdates();

        assertThat(freshUpdates).containsExactly(new FreshUpdate("HomeApp", CORE_2_0, List.of("Nowe okno")));
    }

    @Test
    void tellsAboutTheMoveFromAnOlderHomeAppOnlyOnce() {
        updates(CORE_2_0, List.of(), List.of(), InstallationHistory.EARLIER).freshUpdates();

        List<FreshUpdate> freshUpdates = updates(CORE_2_0, List.of(), List.of(), InstallationHistory.EARLIER)
                .freshUpdates();

        assertThat(freshUpdates).isEmpty();
    }

    @Test
    void staysQuietAboutAModuleAddedSinceTheLastStart() throws IOException {
        updates(CORE_2_0, List.of(), List.of()).freshUpdates();
        ModulePackage library = module(BOOKS_2_1, false);

        List<FreshUpdate> freshUpdates =
                updates(CORE_2_0, List.of(library), List.of(library)).freshUpdates();

        assertThat(freshUpdates).isEmpty();
    }

    @Test
    void offersToGoBackFromAModuleThatHasNotStartedYet() throws IOException {
        ModulePackage earlier = module(BOOKS_2_0, false);
        ModulePackage untried = module(BOOKS_2_1, true);

        Optional<UpdateRollback> rollback =
                updates(CORE_2_0, List.of(untried), List.of(earlier, untried)).rollback();

        assertThat(rollback).contains(new UpdateRollback("Biblioteka", BOOKS_2_0));
    }

    @Test
    void offersToGoBackToTheKeptInstallerOfTheCore() throws IOException {
        Files.createDirectories(updatesFolder());
        Files.writeString(updatesFolder().resolve("HomeApp-1.9.0.msi"), "installer");

        Optional<UpdateRollback> rollback =
                updates(CORE_2_0, List.of(), List.of()).rollback();

        assertThat(rollback).contains(new UpdateRollback("HomeApp", new AppVersion(1, 9, 0)));
    }

    @Test
    void offersNoWayBackWithoutAnEarlierVersion() {
        Optional<UpdateRollback> rollback =
                updates(CORE_2_0, List.of(), List.of()).rollback();

        assertThat(rollback).isEmpty();
    }

    @Test
    void stopsOfferingToGoBackFromAModuleOnceHomeAppStartedWithIt() throws IOException {
        ModulePackage earlier = module(BOOKS_2_0, false);
        ModulePackage untried = module(BOOKS_2_1, true);
        Updates updates = updates(CORE_2_0, List.of(untried), List.of(earlier, untried));

        updates.confirmStart();

        assertThat(updates.rollback()).isEmpty();
    }

    @Test
    void goingBackSetsTheModuleAsideAndStartsHomeAppAgain() throws IOException {
        ModulePackage earlier = module(BOOKS_2_0, false);
        ModulePackage untried = module(BOOKS_2_1, true);

        updates(CORE_2_0, List.of(untried), List.of(earlier, untried)).rollBack();

        assertThat(untried.folder()).doesNotExist();
        assertThat(untried.folder().resolveSibling("2.1.0.rejected")).exists();
        assertThat(restarts).hasValue(1);
        assertThat(dismissedUpdates().isDismissed("books", BOOKS_2_1)).isTrue();
    }

    @Test
    void goesBackFromABrokenModuleWithoutAskingAndNeverOffersItAgain() throws IOException {
        ModulePackage earlier = module(BOOKS_2_0, false);
        ModulePackage untried = module(BOOKS_2_1, true);

        Optional<ModulePackage> previous =
                updates(CORE_2_0, List.of(untried), List.of(earlier, untried)).stepBackFrom(untried);

        assertThat(previous).contains(earlier);
        assertThat(untried.folder().resolveSibling("2.1.0.rejected")).exists();
        assertThat(dismissedUpdates().isDismissed("books", BOOKS_2_1)).isTrue();
        assertThat(restarts).hasValue(0);
    }

    @Test
    void keepsABrokenModuleThatStartedBeforeWhereItIs() throws IOException {
        ModulePackage earlier = module(BOOKS_2_0, false);
        ModulePackage started = module(BOOKS_2_1, false);

        Optional<ModulePackage> previous =
                updates(CORE_2_0, List.of(started), List.of(earlier, started)).stepBackFrom(started);

        assertThat(previous).isEmpty();
        assertThat(started.folder()).exists();
        assertThat(dismissedUpdates().isDismissed("books", BOOKS_2_1)).isFalse();
    }

    private Updates updates(AppVersion coreVersion, List<ModulePackage> loaded, List<ModulePackage> available) {
        return updates(coreVersion, loaded, available, InstallationHistory.NEW);
    }

    private Updates updates(
            AppVersion coreVersion,
            List<ModulePackage> loaded,
            List<ModulePackage> available,
            InstallationHistory installationHistory) {
        ModuleVersions moduleVersions = new ModuleVersions(loaded, available);
        ReleaseCatalog noRelease = Optional::empty;
        UpdateCheck updateCheck = new UpdateCheck(noRelease, coreVersion);
        InstallerDownload installerDownload = new InstallerDownload(httpClient, updatesFolder());
        InstallerSignature installerSignature = new InstallerSignature(Path.of("powershell.exe"), "00");
        SignedInstallerDownload signedDownload = new SignedInstallerDownload(installerDownload, installerSignature);
        InstallerStart installerStart = new InstallerStart(updatesFolder(), homeAppFolder.resolve("HomeApp.exe"));
        CoreUpdates coreUpdates = new CoreUpdates(updateCheck, new UpdateInstallation(signedDownload, installerStart));
        ModuleUpdateCheck moduleUpdateCheck = new ModuleUpdateCheck(moduleIds -> List.of(), loaded);
        SmallDownload smallDownload = new SmallDownload(httpClient);
        ModuleSources moduleSources = new ModuleSources(installerDownload, smallDownload);
        ModuleDownload moduleDownload = new ModuleDownload(moduleSources, new ModuleSignature(anyKey()));
        ModuleUnpacking moduleUnpacking = new ModuleUnpacking(modulesFolder());
        ModuleInstallation moduleInstallation = new ModuleInstallation(moduleDownload, moduleUnpacking);
        ModuleUpdates moduleUpdates = new ModuleUpdates(moduleUpdateCheck, moduleInstallation);
        ApplicationRestart applicationRestart = restarts::incrementAndGet;
        UpdateParts updateParts = new UpdateParts(
                coreUpdates, moduleUpdates, moduleVersions, new ModuleRollback(moduleVersions), applicationRestart);
        SeenVersions seenVersions =
                new SeenVersions(new VersionMemory(updatesFolder().resolve("seen.properties")));
        ReleaseNotesSource releaseNotesSource = new ReleaseNotesSource(smallDownload);
        UpdateMemory updateMemory = new UpdateMemory(
                dismissedUpdates(),
                seenVersions,
                releaseNotesSource,
                new UpdateNotesSettings(coreNotesFile(), POLISH, installationHistory),
                new ReleaseWave(Duration.ofDays(2), Clock.systemUTC()));
        return new HomeAppUpdates(updateParts, updateMemory);
    }

    private DismissedUpdates dismissedUpdates() {
        return new DismissedUpdates(new VersionMemory(updatesFolder().resolve("put-off.properties")));
    }

    private ModulePackage module(AppVersion version, boolean untried) throws IOException {
        Path folder = modulesFolder().resolve("books").resolve(version.text());
        Files.createDirectories(folder);
        if (untried) {
            Files.createFile(folder.resolve(ModuleUnpacking.UNTRIED_MARK));
        }
        return new ModulePackage(LIBRARY, "books", version, CORE_2_0, folder);
    }

    private Path updatesFolder() {
        return homeAppFolder.resolve("updates");
    }

    private Path modulesFolder() {
        return homeAppFolder.resolve("modules");
    }

    private Path coreNotesFile() {
        return homeAppFolder.resolve("changes.json");
    }

    private PublicKey anyKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair().getPublic();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
