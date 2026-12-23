package com.sladamos.launcher.module;

import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/** Finds the module whose classes or files a start failure points at, looking at the deepest cause first. */
public class ModuleCulprit {

    private static final int MAX_CAUSES = 30;
    private static final String URI_SEPARATOR = "/";

    private final LoadedModules loadedModules;

    public ModuleCulprit(LoadedModules loadedModules) {
        this.loadedModules = loadedModules;
    }

    public Optional<ModulePackage> find(Throwable failure) {
        List<Throwable> causes = Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
                .limit(MAX_CAUSES)
                .toList();
        return causes.reversed().stream()
                .map(this::blamedBy)
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<ModulePackage> blamedBy(Throwable cause) {
        Optional<ModulePackage> byClass = Arrays.stream(cause.getStackTrace())
                .map(this::moduleOf)
                .flatMap(Optional::stream)
                .findFirst();
        String message = Objects.requireNonNullElse(cause.getMessage(), "");
        return byClass.or(() -> moduleNamedIn(message));
    }

    private Optional<ModulePackage> moduleOf(StackTraceElement frame) {
        if (!ModuleLoader.CLASS_LOADER_NAME.equals(frame.getClassLoaderName())) {
            return Optional.empty();
        }
        try {
            Class<?> moduleClass = Class.forName(frame.getClassName(), false, loadedModules.classLoader());
            CodeSource codeSource = moduleClass.getProtectionDomain().getCodeSource();
            if (codeSource == null || codeSource.getLocation() == null) {
                return Optional.empty();
            }
            URL location = codeSource.getLocation();
            Path library = Path.of(location.toURI()).toAbsolutePath().normalize();
            return loadedModules.modulePackages().stream()
                    .filter(modulePackage -> library.startsWith(placeOf(modulePackage)))
                    .findFirst();
        } catch (ClassNotFoundException | LinkageError | URISyntaxException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private Optional<ModulePackage> moduleNamedIn(String message) {
        return loadedModules.modulePackages().stream()
                .filter(modulePackage -> namesFolderOf(message, modulePackage))
                .findFirst();
    }

    private boolean namesFolderOf(String message, ModulePackage modulePackage) {
        Path folder = placeOf(modulePackage);
        String windowsWay = folder + File.separator;
        String address = folder.toUri().getRawPath();
        String addressWay = address.endsWith(URI_SEPARATOR) ? address : address + URI_SEPARATOR;
        return message.contains(windowsWay) || message.contains(addressWay);
    }

    private Path placeOf(ModulePackage modulePackage) {
        return modulePackage.folder().toAbsolutePath().normalize();
    }
}
