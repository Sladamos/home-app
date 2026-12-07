package com.sladamos.launcher.module;

import com.sladamos.launcher.update.AppVersion;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleShelf {

    private static final Logger log = LoggerFactory.getLogger(ModuleShelf.class);
    private static final int PLACE_DEPTH = 3;
    private static final BinaryOperator<ModulePackage> NEWER =
            BinaryOperator.maxBy(Comparator.comparing(ModulePackage::version));

    private final List<Path> places;
    private final ModulePackageReader modulePackageReader = new ModulePackageReader();

    public ModuleShelf(List<Path> places) {
        this.places = places;
    }

    public List<ModulePackage> modulesFor(Optional<AppVersion> coreVersion) {
        Map<String, ModulePackage> newestModules = places.stream()
                .flatMap(this::modulesIn)
                .filter(modulePackage ->
                        coreVersion.map(modulePackage::worksWith).orElse(true))
                .collect(Collectors.toMap(ModulePackage::id, modulePackage -> modulePackage, NEWER));
        Collection<ModulePackage> chosenModules = newestModules.values();
        return chosenModules.stream()
                .sorted(Comparator.comparing(ModulePackage::id))
                .toList();
    }

    private Stream<ModulePackage> modulesIn(Path place) {
        if (!Files.isDirectory(place)) {
            return Stream.empty();
        }
        try (Stream<Path> files = Files.find(place, PLACE_DEPTH, (file, attributes) -> isDescription(file))) {
            List<Path> moduleFolders = files.map(Path::getParent).toList();
            return moduleFolders.stream().flatMap(folder -> modulePackageReader.read(folder).stream());
        } catch (IOException | UncheckedIOException exception) {
            log.warn("Could not look for modules in {}: {}", place, exception.getMessage());
            return Stream.empty();
        }
    }

    private boolean isDescription(Path file) {
        Path fileName = file.getFileName();
        return fileName != null && fileName.toString().equals(ModulePackageReader.DESCRIPTION_FILE);
    }
}
