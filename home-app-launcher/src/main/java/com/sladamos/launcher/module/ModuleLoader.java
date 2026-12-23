package com.sladamos.launcher.module;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleLoader {

    public static final String CLASS_LOADER_NAME = "home-app-modules";

    private static final Logger log = LoggerFactory.getLogger(ModuleLoader.class);
    private static final String BUILT_IN_WEB = "classpath:/static/";

    private final ClassLoader coreClassLoader;

    public ModuleLoader(ClassLoader coreClassLoader) {
        this.coreClassLoader = coreClassLoader;
    }

    public LoadedModules load(List<ModulePackage> modulePackages) {
        modulePackages.forEach(modulePackage -> log.info(
                "Loading the module {} {} from {}",
                modulePackage.id(),
                modulePackage.version().text(),
                modulePackage.folder()));
        URL[] libraries = modulePackages.stream()
                .flatMap(this::librariesOf)
                .map(this::addressOf)
                .toArray(URL[]::new);
        URLClassLoader moduleClassLoader = new URLClassLoader(CLASS_LOADER_NAME, libraries, coreClassLoader);
        List<String> webLocations = new ArrayList<>();
        webLocations.add(BUILT_IN_WEB);
        modulePackages.stream()
                .map(ModulePackage::webFolder)
                .filter(Files::isDirectory)
                .map(this::webLocationOf)
                .forEach(webLocations::add);
        return new LoadedModules(moduleClassLoader, List.copyOf(webLocations), List.copyOf(modulePackages));
    }

    private Stream<Path> librariesOf(ModulePackage modulePackage) {
        Path libraryFolder = modulePackage.libraryFolder();
        if (!Files.isDirectory(libraryFolder)) {
            return Stream.empty();
        }
        try (Stream<Path> files = Files.list(libraryFolder)) {
            List<Path> libraries = files.filter(file -> file.toString().endsWith(".jar"))
                    .sorted()
                    .toList();
            return libraries.stream();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private URL addressOf(Path library) {
        try {
            return library.toUri().toURL();
        } catch (MalformedURLException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private String webLocationOf(Path webFolder) {
        String address = webFolder.toUri().toString();
        return address.endsWith("/") ? address : address + "/";
    }
}
