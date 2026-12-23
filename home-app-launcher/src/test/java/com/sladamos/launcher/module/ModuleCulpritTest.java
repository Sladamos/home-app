package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.module.sample.SampleModuleBean;
import com.sladamos.launcher.update.AppVersion;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleCulpritTest {

    private static final AppVersion CORE = new AppVersion(2, 7, 0);
    private static final String SAMPLE_CLASS = SampleModuleBean.class.getName();

    @TempDir
    private Path modulesFolder;

    private URLClassLoader moduleClassLoader;

    @AfterEach
    void closeTheModules() throws IOException {
        if (moduleClassLoader != null) {
            moduleClassLoader.close();
        }
    }

    @Test
    void blamesTheModuleWhoseClassFailed() throws IOException {
        ModulePackage books = module("books", "2.6.1");
        ModulePackage finance = module("finance", "1.16.1");
        Path financeLibrary = libraryWithTheSampleClass(finance);
        ModuleCulprit moduleCulprit = culprit(List.of(books, finance), financeLibrary);
        IllegalStateException failure = new IllegalStateException("Cannot read the kind of the database");
        failure.setStackTrace(new StackTraceElement[] {
            frame("java.base", "java.sql.DriverManager"), frame("home-app-modules", SAMPLE_CLASS)
        });
        RuntimeException wrapped = new RuntimeException("Error creating bean", failure);

        Optional<ModulePackage> brokenModule = moduleCulprit.find(wrapped);

        assertThat(brokenModule).contains(finance);
    }

    @Test
    void blamesTheModuleWhoseFileTheFailureNames() throws IOException {
        ModulePackage books = module("books", "2.6.1");
        ModulePackage finance = module("finance", "1.16.1");
        Path financeLibrary = libraryWithTheSampleClass(finance);
        ModuleCulprit moduleCulprit = culprit(List.of(books, finance), financeLibrary);
        String classInTheModule = "jar:" + financeLibrary.toUri() + "!/com/sladamos/finance/Broken.class";
        RuntimeException failure =
                new RuntimeException("Failed to read candidate component class: URL [" + classInTheModule + "]");

        Optional<ModulePackage> brokenModule = moduleCulprit.find(failure);

        assertThat(brokenModule).contains(finance);
    }

    @Test
    void blamesTheModuleWhoseFolderTheFailureNamesTheWindowsWay() throws IOException {
        ModulePackage books = module("books", "2.6.1");
        ModulePackage finance = module("finance", "1.16.1");
        ModuleCulprit moduleCulprit = culprit(List.of(books, finance), libraryWithTheSampleClass(finance));
        Path script = finance.folder().resolve("lib").resolve("V30__broken.sql");
        RuntimeException failure = new RuntimeException("Migration failed in " + script);

        assertThat(moduleCulprit.find(failure)).contains(finance);
    }

    @Test
    void blamesNoModuleForAFailureOfHomeAppItself() throws IOException {
        ModulePackage finance = module("finance", "1.16.1");
        ModuleCulprit moduleCulprit = culprit(List.of(finance), libraryWithTheSampleClass(finance));
        IllegalStateException failure = new IllegalStateException("database is locked by another program");
        failure.setStackTrace(new StackTraceElement[] {frame("app", "com.sladamos.launcher.HomeAppLauncher")});

        assertThat(moduleCulprit.find(failure)).isEmpty();
    }

    @Test
    void tellsApartVersionsWhoseNumbersStartTheSame() throws IOException {
        ModulePackage finance = module("finance", "1.16.1");
        ModuleCulprit moduleCulprit = culprit(List.of(finance), libraryWithTheSampleClass(finance));
        Path otherVersion = modulesFolder.resolve("finance").resolve("1.16.10").resolve("lib");
        RuntimeException failure = new RuntimeException("Cannot open " + otherVersion + " or " + otherVersion.toUri());

        assertThat(moduleCulprit.find(failure)).isEmpty();
    }

    @Test
    void blamesNoModuleForAClassItCannotFind() throws IOException {
        ModulePackage finance = module("finance", "1.16.1");
        ModuleCulprit moduleCulprit = culprit(List.of(finance), libraryWithTheSampleClass(finance));
        IllegalStateException failure = new IllegalStateException("gone");
        failure.setStackTrace(new StackTraceElement[] {frame("home-app-modules", "com.sladamos.finance.Missing")});

        assertThat(moduleCulprit.find(failure)).isEmpty();
    }

    private ModuleCulprit culprit(List<ModulePackage> modulePackages, Path library) throws IOException {
        moduleClassLoader = new URLClassLoader(
                "home-app-modules", new URL[] {library.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
        return new ModuleCulprit(new LoadedModules(moduleClassLoader, List.of(), modulePackages));
    }

    private StackTraceElement frame(String classLoaderName, String className) {
        return new StackTraceElement(classLoaderName, null, null, className, "afterPropertiesSet", "Some.java", 12);
    }

    private ModulePackage module(String id, String version) throws IOException {
        Path folder = modulesFolder.resolve(id).resolve(version);
        Files.createDirectories(folder.resolve("lib"));
        String[] parts = version.split("\\.");
        AppVersion appVersion =
                new AppVersion(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        return new ModulePackage(new ModuleNames(id, id), id, appVersion, CORE, folder);
    }

    private Path libraryWithTheSampleClass(ModulePackage modulePackage) throws IOException {
        Path library = modulePackage.libraryFolder().resolve("home-app-" + modulePackage.id() + ".jar");
        String entry = SAMPLE_CLASS.replace('.', '/') + ".class";
        try (OutputStream file = Files.newOutputStream(library);
                JarOutputStream jar = new JarOutputStream(file);
                InputStream classFile = SampleModuleBean.class.getClassLoader().getResourceAsStream(entry)) {
            jar.putNextEntry(new JarEntry(entry));
            classFile.transferTo(jar);
            jar.closeEntry();
        }
        return library;
    }
}
