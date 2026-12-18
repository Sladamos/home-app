package com.sladamos.launcher.module.choice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.module.choice.application.ModuleChangeFailedException;
import com.sladamos.core.module.choice.application.OfferedModule;
import com.sladamos.launcher.module.ChosenModules;
import com.sladamos.launcher.module.InstalledModules;
import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.module.ModulePlaces;
import com.sladamos.launcher.module.ModuleSearch;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.InstallerDownload;
import com.sladamos.launcher.update.ReleaseSource;
import com.sladamos.launcher.update.SmallDownload;
import com.sladamos.launcher.update.StubServer;
import com.sladamos.launcher.update.StubServer.StubAnswer;
import com.sladamos.launcher.update.UpdateFailedException;
import com.sladamos.launcher.update.github.GitHubModuleReleaseCatalog;
import com.sladamos.launcher.update.github.GitHubReleaseFeed;
import com.sladamos.launcher.update.module.ModuleDownload;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleSignature;
import com.sladamos.launcher.update.module.ModuleSources;
import com.sladamos.launcher.update.module.ModuleUnpacking;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleChoiceServiceTest {

    private static final AppVersion CORE_2_0 = new AppVersion(2, 0, 0);
    private static final String BOOKS = "id=books\nversion=2.0.0\nrequires-core=2.0.0\nname.pl=Biblioteka\n";
    private static final String GARDEN =
            "id=garden\nversion=1.0.0\nrequires-core=2.0.0\nname.pl=Ogród\nname.en=Garden\n";
    private static final String ORCHARD =
            "id=orchard\nversion=1.0.0\nrequires-core=3.0.0\nname.pl=Sad\nname.en=Orchard\n";

    @TempDir
    private Path application;

    @TempDir
    private Path homeAppFolder;

    private final StubServer stubServer = new StubServer();
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final KeyPair homeAppKey = keyPair();
    private final List<String> publishedReleases = new ArrayList<>();
    private URI releases;

    @BeforeEach
    void bundleTheLibrary() throws IOException {
        Path bundled = application.resolve("app/modules/books");
        Files.createDirectories(bundled);
        Files.writeString(bundled.resolve("module.properties"), BOOKS, StandardCharsets.UTF_8);
        releases = stubServer.answering("/releases", new StubAnswer(200, "[]".getBytes(StandardCharsets.UTF_8)));
    }

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    @Test
    void offersTheBundledLibraryChosenBeforeAnythingIsChosen() {
        ModuleOptions moduleOptions = service().options();

        assertThat(moduleOptions.publishedKnown()).isTrue();
        assertThat(moduleOptions.options()).hasSize(1);
        ModuleOption library = moduleOptions.options().getFirst();
        assertThat(library.id()).isEqualTo("books");
        assertThat(library.names().pl()).isEqualTo("Biblioteka");
        assertThat(library.installedVersion()).contains(CORE_2_0);
        assertThat(library.chosen()).isTrue();
        assertThat(library.available()).isTrue();
    }

    @Test
    void offersAPublishedModuleThatIsNotInstalled() throws Exception {
        publish("garden", GARDEN, signed(zipWith(GARDEN)));

        List<ModuleOption> options = service().options().options();

        assertThat(options).extracting(ModuleOption::id).containsExactly("books", "garden");
        ModuleOption garden = options.getLast();
        assertThat(garden.names()).isEqualTo(new ModuleNames("Ogród", "Garden"));
        assertThat(garden.installedVersion()).isEmpty();
        assertThat(garden.chosen()).isFalse();
        assertThat(garden.available()).isTrue();
        assertThat(garden.downloadBytes()).isPositive();
    }

    @Test
    void showsOneOptionForAModuleThatIsInstalledAndPublished() throws Exception {
        publish("books", BOOKS, signed(zipWith(BOOKS)));

        List<ModuleOption> options = service().options().options();

        assertThat(options).extracting(ModuleOption::id).containsExactly("books");
        assertThat(options.getFirst().installedVersion()).contains(CORE_2_0);
    }

    @Test
    void offersOnlyInstalledModulesWhenGitHubCannotBeReached() {
        stubServer.answering("/releases", new StubAnswer(503, new byte[0]));

        ModuleOptions moduleOptions = service().options();

        assertThat(moduleOptions.publishedKnown()).isFalse();
        assertThat(moduleOptions.options()).extracting(ModuleOption::id).containsExactly("books");
    }

    @Test
    void marksAModuleThatNeedsANewerHomeAppAsUnavailable() throws Exception {
        publish("orchard", ORCHARD, signed(zipWith(ORCHARD)));

        ModuleOption orchard = service().options().options().getLast();

        assertThat(orchard.id()).isEqualTo("orchard");
        assertThat(orchard.available()).isFalse();
        assertThat(orchard.requiredCore()).isEqualTo(new AppVersion(3, 0, 0));
    }

    @Test
    void leavesOutAPublishedModuleWhoseDescriptionCannotBeRead() throws Exception {
        publish("garden", "not a module", signed(zipWith(GARDEN)));

        List<ModuleOption> options = service().options().options();

        assertThat(options).extracting(ModuleOption::id).containsExactly("books");
    }

    @Test
    void showsAModuleLeftOutEarlierAsNotChosen() {
        chosenModules().remember(Set.of("garden"));

        ModuleOption library = service().options().options().getFirst();

        assertThat(library.chosen()).isFalse();
        assertThat(library.installedVersion()).contains(CORE_2_0);
    }

    @Test
    void remembersTheChoiceOfInstalledModulesWithoutDownloading() {
        ModuleChoiceService service = service();
        List<ModuleOption> options = service.options().options();

        service.choose(options, percent -> {});

        assertThat(chosenModules().read().includes("books")).isTrue();
        assertThat(homeAppFolder.resolve("modules/books")).doesNotExist();
    }

    @Test
    void downloadsAChosenModuleSoItLoadsAtTheNextStart() throws Exception {
        publish("garden", GARDEN, signed(zipWith(GARDEN)));
        ModuleChoiceService service = service();
        List<ModuleOption> options = service.options().options();

        service.choose(options, percent -> {});

        List<ModulePackage> loaded = installedModules().loaded();
        assertThat(loaded).extracting(ModulePackage::id).containsExactly("books", "garden");
    }

    @Test
    void stopsLoadingAModuleThatIsNoLongerChosen() throws Exception {
        publish("garden", GARDEN, signed(zipWith(GARDEN)));
        ModuleChoiceService service = service();
        List<ModuleOption> gardenOnly = service.options().options().stream()
                .filter(option -> option.id().equals("garden"))
                .toList();

        service.choose(gardenOnly, percent -> {});

        assertThat(installedModules().loaded()).extracting(ModulePackage::id).containsExactly("garden");
        assertThat(installedModules().available()).extracting(ModulePackage::id).contains("books");
    }

    @Test
    void refusesToLeaveHomeAppWithoutModules() {
        ModuleChoiceService service = service();

        assertThatThrownBy(() -> service.choose(List.of(), percent -> {})).isInstanceOf(NoModuleChosenException.class);
        assertThat(chosenModules().read().isMade()).isFalse();
    }

    @Test
    void refusesAModuleThatNeedsANewerHomeApp() throws Exception {
        publish("orchard", ORCHARD, signed(zipWith(ORCHARD)));
        ModuleChoiceService service = service();
        List<ModuleOption> options = service.options().options();

        assertThatThrownBy(() -> service.choose(options, percent -> {})).isInstanceOf(UnavailableModuleException.class);
        assertThat(chosenModules().read().isMade()).isFalse();
        assertThat(homeAppFolder.resolve("modules/orchard")).doesNotExist();
    }

    @Test
    void keepsThePreviousChoiceWhenTheDownloadIsNotSignedByHomeApp() throws Exception {
        chosenModules().remember(Set.of("books"));
        byte[] gardenPackage = zipWith(GARDEN);
        publish("garden", GARDEN, new SignedPackage(gardenPackage, signatureBy(keyPair(), gardenPackage)));
        ModuleChoiceService service = service();
        List<ModuleOption> options = service.options().options();

        assertThatThrownBy(() -> service.choose(options, percent -> {})).isInstanceOf(UpdateFailedException.class);
        assertThat(chosenModules().read().includes("garden")).isFalse();
        assertThat(homeAppFolder.resolve("modules/garden/1.0.0")).doesNotExist();
    }

    @Test
    void turnsAModuleOnAndOffAgainFromTheSettings() throws Exception {
        publish("garden", GARDEN, signed(zipWith(GARDEN)));
        LauncherModuleManager moduleManager = new LauncherModuleManager(this::service, () -> {});

        moduleManager.turnOn("garden");

        OfferedModule garden = moduleManager.offered().modules().getLast();
        assertThat(garden.chosen()).isTrue();
        assertThat(garden.installed()).isTrue();
        assertThat(garden.names().pl()).isEqualTo("Ogród");
        assertThat(installedModules().loaded()).extracting(ModulePackage::id).containsExactly("books", "garden");

        moduleManager.turnOff("garden");
        assertThat(installedModules().loaded()).extracting(ModulePackage::id).containsExactly("books");

        moduleManager.turnOn("garden");
        assertThat(installedModules().loaded()).extracting(ModulePackage::id).containsExactly("books", "garden");
    }

    @Test
    void reportsAModuleThatCannotBeTurnedOn() throws Exception {
        publish("orchard", ORCHARD, signed(zipWith(ORCHARD)));
        LauncherModuleManager moduleManager = new LauncherModuleManager(this::service, () -> {});

        assertThatThrownBy(() -> moduleManager.turnOn("orchard")).isInstanceOf(ModuleChangeFailedException.class);
        assertThatThrownBy(() -> moduleManager.turnOn("unknown")).isInstanceOf(ModuleChangeFailedException.class);
        assertThat(chosenModules().read().isMade()).isFalse();
    }

    private ModuleChoiceService service() {
        GitHubReleaseFeed releaseFeed = new GitHubReleaseFeed(new ReleaseSource(releases, "books-pc-"), false);
        GitHubModuleReleaseCatalog catalog = new GitHubModuleReleaseCatalog(httpClient, releaseFeed);
        SmallDownload smallDownload = new SmallDownload(httpClient);
        InstallerDownload packageDownload = new InstallerDownload(httpClient, homeAppFolder.resolve("updates/modules"));
        ModuleSources moduleSources = new ModuleSources(packageDownload, smallDownload);
        ModuleDownload moduleDownload = new ModuleDownload(moduleSources, new ModuleSignature(homeAppKey.getPublic()));
        ModuleUnpacking moduleUnpacking = new ModuleUnpacking(homeAppFolder.resolve("modules"));
        ModuleInstallation moduleInstallation = new ModuleInstallation(moduleDownload, moduleUnpacking);
        ModuleChoiceParts parts = new ModuleChoiceParts(
                chosenModules(),
                installedModules(),
                catalog,
                new ModuleDescriptionSource(smallDownload),
                moduleInstallation,
                CORE_2_0);
        return new ModuleChoiceService(parts);
    }

    private ModuleVersions installedModules() {
        String executable = application.resolve("HomeApp.exe").toString();
        return new InstalledModules().find(new ModuleSearch(executable, CORE_2_0.text(), modulePlaces()));
    }

    private ChosenModules chosenModules() {
        return new ChosenModules(modulePlaces().chosenModulesFile());
    }

    private ModulePlaces modulePlaces() {
        Path modulesFolder = homeAppFolder.resolve("modules");
        return new ModulePlaces(modulesFolder, modulesFolder.resolve("chosen.properties"));
    }

    private void publish(String id, String description, SignedPackage signedPackage) throws GeneralSecurityException {
        String version = "1.0.0";
        if (id.equals("books")) {
            version = "2.0.0";
        }
        String name = "HomeApp-" + id + "-" + version;
        URI packageAddress = stubServer.answering("/" + name + ".zip", new StubAnswer(200, signedPackage.content()));
        URI signatureAddress =
                stubServer.answering("/" + name + ".zip.sig", new StubAnswer(200, signedPackage.signature()));
        byte[] descriptionBytes = description.getBytes(StandardCharsets.UTF_8);
        URI descriptionAddress =
                stubServer.answering("/" + name + ".properties", new StubAnswer(200, descriptionBytes));
        String sha256 =
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(signedPackage.content()));
        publishedReleases.add(
                """
                {"tag_name":"%s-pc-v%s","html_url":"https://example.org/%s","draft":false,"prerelease":false,"assets":[
                 {"name":"%s.zip","size":%d,"digest":"sha256:%s","browser_download_url":"%s"},
                 {"name":"%s.zip.sig","size":%d,"digest":"sha256:00","browser_download_url":"%s"},
                 {"name":"%s.properties","size":%d,"digest":"sha256:00","browser_download_url":"%s"}]}
                """
                        .formatted(
                                id,
                                version,
                                name,
                                name,
                                signedPackage.content().length,
                                sha256,
                                packageAddress,
                                name,
                                signedPackage.signature().length,
                                signatureAddress,
                                name,
                                descriptionBytes.length,
                                descriptionAddress));
        byte[] releaseList = ("[" + String.join(",", publishedReleases) + "]").getBytes(StandardCharsets.UTF_8);
        releases = stubServer.answering("/releases", new StubAnswer(200, releaseList));
    }

    private SignedPackage signed(byte[] content) throws GeneralSecurityException {
        return new SignedPackage(content, signatureBy(homeAppKey, content));
    }

    private byte[] signatureBy(KeyPair keyPair, byte[] content) throws GeneralSecurityException {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(keyPair.getPrivate());
        signature.update(content);
        return signature.sign();
    }

    private byte[] zipWith(String description) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("module.properties"));
            zip.write(description.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    private KeyPair keyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record SignedPackage(byte[] content, byte[] signature) {}
}
