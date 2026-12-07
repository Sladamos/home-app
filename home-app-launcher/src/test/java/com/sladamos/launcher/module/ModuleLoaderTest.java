package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.update.AppVersion;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleLoaderTest {

    private static final AppVersion VERSION = new AppVersion(2, 0, 0);
    private static final String MODULE_SETTINGS = "finance-module.properties";

    @TempDir
    private Path moduleFolder;

    private final ModuleLoader moduleLoader = new ModuleLoader(getClass().getClassLoader());

    @Test
    void makesTheLibrariesOfAModuleAvailable() throws IOException {
        Files.createDirectories(moduleFolder.resolve("lib"));
        writeLibrary(moduleFolder.resolve("lib/finance.jar"));

        try (LoadedModules loadedModules = moduleLoader.load(List.of(financeModule()));
                InputStream settings = loadedModules.classLoader().getResourceAsStream(MODULE_SETTINGS)) {
            assertThat(settings).isNotNull();
        }
    }

    @Test
    void servesTheWebClientOfAModuleFromItsFolder() throws IOException {
        Files.createDirectories(moduleFolder.resolve("web/finance"));

        LoadedModules loadedModules = moduleLoader.load(List.of(financeModule()));

        assertThat(loadedModules.webLocations())
                .containsExactly(
                        "classpath:/static/",
                        moduleFolder.resolve("web").toUri().toString());
    }

    @Test
    void keepsTheBuiltInWebClientsWithoutModules() {
        LoadedModules loadedModules = moduleLoader.load(List.of());

        assertThat(loadedModules.webLocations()).containsExactly("classpath:/static/");
    }

    private ModulePackage financeModule() {
        return new ModulePackage(new ModuleNames("Finanse", "Finance"), "finance", VERSION, VERSION, moduleFolder);
    }

    private void writeLibrary(Path library) throws IOException {
        try (OutputStream file = Files.newOutputStream(library);
                JarOutputStream jar = new JarOutputStream(file)) {
            jar.putNextEntry(new JarEntry(MODULE_SETTINGS));
            jar.write("finance.enabled=true".getBytes(StandardCharsets.UTF_8));
            jar.closeEntry();
        }
    }
}
