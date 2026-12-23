package com.sladamos.launcher.update.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ReleaseInstaller;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleUnpackingTest {

    private static final String DESCRIPTION = "id=books\nversion=2.1.0\nrequires-core=2.0.0\n";
    private static final ModuleRelease BOOKS_2_1 = new ModuleRelease(
            "books",
            new AppVersion(2, 1, 0),
            new ReleaseInstaller("HomeApp-books-2.1.0.zip", URI.create("https://example.org/p.zip"), 1L, "aa"),
            new ModuleReleaseFiles(URI.create("https://example.org/p.zip.sig"), Optional.empty(), Optional.empty()),
            Instant.EPOCH);

    @TempDir
    private Path downloads;

    @TempDir
    private Path modulesFolder;

    @Test
    void unpacksTheModuleIntoAFolderOfItsVersion() throws IOException {
        Path downloaded = zipWith(Map.of("module.properties", DESCRIPTION, "lib/books.jar", "jar"));

        ModulePackage unpacked = new ModuleUnpacking(modulesFolder).unpack(downloaded, BOOKS_2_1);

        assertThat(unpacked.folder()).isEqualTo(modulesFolder.resolve("books/2.1.0"));
        assertThat(unpacked.folder().resolve("lib/books.jar")).hasContent("jar");
        assertThat(unpacked.folder().resolve(ModuleUnpacking.UNTRIED_MARK)).exists();
    }

    @Test
    void refusesAPackageThatDescribesAnotherVersion() throws IOException {
        Path downloaded = zipWith(Map.of("module.properties", "id=books\nversion=2.0.0\nrequires-core=2.0.0\n"));
        ModuleUnpacking moduleUnpacking = new ModuleUnpacking(modulesFolder);

        assertThatThrownBy(() -> moduleUnpacking.unpack(downloaded, BOOKS_2_1))
                .isInstanceOf(UpdateFailedException.class);
        assertThat(modulesFolder.resolve("books/2.1.0")).doesNotExist();
        assertThat(modulesFolder.resolve("books/2.1.0.partial")).doesNotExist();
    }

    @Test
    void refusesFilesThatPointOutsideTheModuleFolder() throws IOException {
        Path downloaded = zipWith(Map.of("module.properties", DESCRIPTION, "../../escaped.txt", "x"));
        ModuleUnpacking moduleUnpacking = new ModuleUnpacking(modulesFolder);

        assertThatThrownBy(() -> moduleUnpacking.unpack(downloaded, BOOKS_2_1))
                .isInstanceOf(UpdateFailedException.class);
        assertThat(modulesFolder.resolveSibling("escaped.txt")).doesNotExist();
    }

    @Test
    void keepsOnlyTheChosenVersions() throws IOException {
        Files.createDirectories(modulesFolder.resolve("books/1.9.0"));
        Files.createDirectories(modulesFolder.resolve("books/2.0.0"));
        Files.createDirectories(modulesFolder.resolve("books/2.1.0"));

        new ModuleUnpacking(modulesFolder)
                .keepOnly("books", List.of(modulesFolder.resolve("books/2.0.0"), modulesFolder.resolve("books/2.1.0")));

        assertThat(modulesFolder.resolve("books/1.9.0")).doesNotExist();
        assertThat(modulesFolder.resolve("books/2.0.0")).exists();
        assertThat(modulesFolder.resolve("books/2.1.0")).exists();
    }

    private Path zipWith(Map<String, String> files) throws IOException {
        Path downloaded = downloads.resolve("HomeApp-books-2.1.0.zip");
        try (OutputStream output = Files.newOutputStream(downloaded);
                ZipOutputStream zip = new ZipOutputStream(output)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return downloaded;
    }
}
