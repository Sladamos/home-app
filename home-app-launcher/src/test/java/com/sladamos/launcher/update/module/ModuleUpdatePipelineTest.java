package com.sladamos.launcher.update.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.launcher.module.InstalledModules;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.module.ModulePlaces;
import com.sladamos.launcher.module.ModuleSearch;
import com.sladamos.launcher.update.InstallerDownload;
import com.sladamos.launcher.update.ReleaseSource;
import com.sladamos.launcher.update.SmallDownload;
import com.sladamos.launcher.update.StubServer;
import com.sladamos.launcher.update.StubServer.StubAnswer;
import com.sladamos.launcher.update.UpdateFailedException;
import com.sladamos.launcher.update.github.GitHubModuleReleaseCatalog;
import com.sladamos.launcher.update.github.GitHubReleaseFeed;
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
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleUpdatePipelineTest {

    private static final String DESCRIPTION_2_0 = "id=books\nversion=2.0.0\nrequires-core=2.0.0\nname.pl=Biblioteka\n";
    private static final String DESCRIPTION_2_1 = "id=books\nversion=2.1.0\nrequires-core=2.0.0\nname.pl=Biblioteka\n";
    private static final String CORE_VERSION = "2.0.0";

    @TempDir
    private Path application;

    @TempDir
    private Path homeAppFolder;

    private final StubServer stubServer = new StubServer();
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final KeyPair homeAppKey = keyPair();
    private URI releases;

    @BeforeEach
    void bundleTheLibrary() throws IOException {
        Path bundled = application.resolve("app/modules/books");
        Files.createDirectories(bundled);
        Files.writeString(bundled.resolve("module.properties"), DESCRIPTION_2_0);
    }

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    @Test
    void installsANewerLibraryThatHomeAppLoadsAtTheNextStart() throws Exception {
        byte[] modulePackage = zipWith(DESCRIPTION_2_1);
        publish(modulePackage, signatureOf(modulePackage));

        ModuleUpdates moduleUpdates = moduleUpdates(homeAppKey);
        List<AvailableModuleUpdate> newerReleases = moduleUpdates.newerReleases();
        assertThat(newerReleases).hasSize(1);
        installation(homeAppKey).install(newerReleases.getFirst(), percent -> {});

        List<ModulePackage> loadedAtNextStart = installedModules().loaded();
        assertThat(loadedAtNextStart).hasSize(1);
        assertThat(loadedAtNextStart.getFirst().version().text()).isEqualTo("2.1.0");
        assertThat(loadedAtNextStart.getFirst().folder())
                .isEqualTo(modulesFolder().resolve("books/2.1.0"));
    }

    @Test
    void refusesALibraryNotSignedByHomeApp() throws Exception {
        byte[] modulePackage = zipWith(DESCRIPTION_2_1);
        publish(modulePackage, signatureOf(modulePackage));
        KeyPair otherKey = keyPair();

        List<AvailableModuleUpdate> newerReleases = moduleUpdates(otherKey).newerReleases();
        ModuleInstallation installation = installation(otherKey);

        assertThatThrownBy(() -> installation.install(newerReleases.getFirst(), percent -> {}))
                .isInstanceOf(UpdateFailedException.class);
        assertThat(installedModules().loaded().getFirst().version().text()).isEqualTo("2.0.0");
        assertThat(modulesFolder().resolve("books/2.1.0")).doesNotExist();
    }

    private ModuleUpdates moduleUpdates(KeyPair trustedKey) {
        GitHubReleaseFeed releaseFeed = new GitHubReleaseFeed(new ReleaseSource(releases, "books-pc-"), false);
        GitHubModuleReleaseCatalog catalog = new GitHubModuleReleaseCatalog(httpClient, releaseFeed);
        ModuleUpdateCheck check =
                new ModuleUpdateCheck(catalog, installedModules().loaded());
        return new ModuleUpdates(check, installation(trustedKey));
    }

    private ModuleInstallation installation(KeyPair trustedKey) {
        InstallerDownload packageDownload = new InstallerDownload(httpClient, homeAppFolder.resolve("updates/modules"));
        ModuleSources moduleSources = new ModuleSources(packageDownload, new SmallDownload(httpClient));
        ModuleSignature moduleSignature = new ModuleSignature(trustedKey.getPublic());
        ModuleDownload moduleDownload = new ModuleDownload(moduleSources, moduleSignature);
        return new ModuleInstallation(moduleDownload, new ModuleUnpacking(modulesFolder()));
    }

    private ModuleVersions installedModules() {
        Path executable = application.resolve("HomeApp.exe");
        ModuleSearch moduleSearch = new ModuleSearch(executable.toString(), CORE_VERSION, modulePlaces());
        return new InstalledModules().find(moduleSearch);
    }

    private ModulePlaces modulePlaces() {
        return new ModulePlaces(modulesFolder(), modulesFolder().resolve("chosen.properties"));
    }

    private Path modulesFolder() {
        return homeAppFolder.resolve("modules");
    }

    private void publish(byte[] modulePackage, byte[] signature) throws GeneralSecurityException {
        URI packageAddress = stubServer.answering("/HomeApp-books-2.1.0.zip", new StubAnswer(200, modulePackage));
        URI signatureAddress = stubServer.answering("/HomeApp-books-2.1.0.zip.sig", new StubAnswer(200, signature));
        String sha256 =
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(modulePackage));
        String releaseJson =
                """
                [{"tag_name":"books-pc-v2.1.0","html_url":"https://example.org/books-v2.1.0","draft":false,
                  "prerelease":false,"assets":[
                  {"name":"HomeApp-books-2.1.0.zip","size":%d,"digest":"sha256:%s","browser_download_url":"%s"},
                  {"name":"HomeApp-books-2.1.0.zip.sig","size":%d,"digest":"sha256:00","browser_download_url":"%s"}]}]
                """
                        .formatted(modulePackage.length, sha256, packageAddress, signature.length, signatureAddress);
        byte[] releaseList = releaseJson.getBytes(StandardCharsets.UTF_8);
        this.releases = stubServer.answering("/releases", new StubAnswer(200, releaseList));
    }

    private byte[] zipWith(String description) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("module.properties"));
            zip.write(description.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("lib/home-app-books-1.0.jar"));
            zip.write("jar".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    private byte[] signatureOf(byte[] content) throws GeneralSecurityException {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(homeAppKey.getPrivate());
        signature.update(content);
        return signature.sign();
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
}
