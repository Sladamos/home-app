package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.module.ModulePackageReader;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleUnpacking {

    public static final String UNTRIED_MARK = "untried";

    private static final Logger log = LoggerFactory.getLogger(ModuleUnpacking.class);
    private static final String PARTIAL = ".partial";

    private final Path modulesFolder;
    private final ModulePackageReader modulePackageReader = new ModulePackageReader();

    public ModuleUnpacking(Path modulesFolder) {
        this.modulesFolder = modulesFolder;
    }

    public ModulePackage unpack(Path downloadedPackage, ModuleRelease release) {
        Path moduleFolder = modulesFolder.resolve(release.moduleId());
        String versionText = release.version().text();
        Path target = moduleFolder.resolve(versionText);
        Path partial = moduleFolder.resolve(versionText + PARTIAL);
        try {
            deleteTree(partial);
            Files.createDirectories(partial);
            extract(downloadedPackage, partial);
            ModulePackage unpacked = describedPackage(partial, release);
            Files.createFile(partial.resolve(UNTRIED_MARK));
            deleteTree(target);
            Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE);
            return new ModulePackage(
                    unpacked.names(), unpacked.id(), unpacked.version(), unpacked.requiredCore(), target);
        } catch (IOException exception) {
            deleteQuietly(partial);
            throw new UpdateFailedException("Could not unpack " + downloadedPackage.getFileName(), exception);
        } catch (RuntimeException exception) {
            deleteQuietly(partial);
            throw exception;
        }
    }

    public void keepOnly(String moduleId, List<Path> keptFolders) {
        Path moduleFolder = modulesFolder.resolve(moduleId);
        if (!Files.isDirectory(moduleFolder)) {
            return;
        }
        List<Path> kept = keptFolders.stream().map(Path::toAbsolutePath).toList();
        try (Stream<Path> versions = Files.list(moduleFolder)) {
            List<Path> outdated = versions.filter(Files::isDirectory)
                    .filter(version -> !kept.contains(version.toAbsolutePath()))
                    .toList();
            outdated.forEach(this::deleteQuietly);
        } catch (IOException exception) {
            log.warn("Could not look for old versions of {}", moduleId, exception);
        }
    }

    private void extract(Path downloadedPackage, Path destination) throws IOException {
        Path root = destination.toAbsolutePath().normalize();
        try (InputStream file = Files.newInputStream(downloadedPackage);
                ZipInputStream zip = new ZipInputStream(file)) {
            ZipEntry entry = zip.getNextEntry();
            while (entry != null) {
                Path entryPath = root.resolve(entry.getName()).normalize();
                if (!entryPath.startsWith(root)) {
                    throw new UpdateFailedException(entry.getName() + " points outside the module folder");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(entryPath);
                } else {
                    Files.createDirectories(entryPath.getParent());
                    Files.copy(zip, entryPath, StandardCopyOption.REPLACE_EXISTING);
                }
                entry = zip.getNextEntry();
            }
        }
    }

    private ModulePackage describedPackage(Path folder, ModuleRelease release) {
        Optional<ModulePackage> described = modulePackageReader.read(folder);
        ModulePackage modulePackage = described.orElseThrow(
                () -> new UpdateFailedException("The package of " + release.moduleId() + " has no description"));
        boolean sameModule = modulePackage.id().equals(release.moduleId());
        boolean sameVersion = modulePackage.version().equals(release.version());
        if (!sameModule || !sameVersion) {
            throw new UpdateFailedException("The package of " + release.moduleId() + " describes another module");
        }
        return modulePackage;
    }

    private void deleteTree(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> files = Files.walk(folder)) {
            List<Path> deepestFirst = files.sorted(Comparator.reverseOrder()).toList();
            for (Path file : deepestFirst) {
                Files.delete(file);
            }
        }
    }

    private void deleteQuietly(Path folder) {
        try {
            deleteTree(folder);
        } catch (IOException exception) {
            log.warn("Could not delete {}", folder, exception);
        }
    }
}
