package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChosenModulesTest {

    @TempDir
    private Path homeAppFolder;

    private ChosenModules chosenModules() {
        return new ChosenModules(homeAppFolder.resolve("modules/chosen.properties"));
    }

    @Test
    void includesEveryModuleBeforeAnythingIsChosen() {
        ModuleChoice choice = chosenModules().read();

        assertThat(choice.isMade()).isFalse();
        assertThat(choice.includes("books")).isTrue();
        assertThat(choice.includes("finance")).isTrue();
    }

    @Test
    void remembersTheChosenModules() {
        chosenModules().remember(Set.of("books", "finance"));

        ModuleChoice choice = chosenModules().read();

        assertThat(choice.isMade()).isTrue();
        assertThat(choice.includes("books")).isTrue();
        assertThat(choice.includes("finance")).isTrue();
        assertThat(choice.includes("garden")).isFalse();
    }

    @Test
    void forgetsAModuleChosenBefore() {
        chosenModules().remember(Set.of("books", "finance"));

        chosenModules().remember(Set.of("finance"));

        assertThat(chosenModules().read().includes("books")).isFalse();
    }

    @Test
    void ignoresSpacesAndEmptyEntries() throws IOException {
        Path file = homeAppFolder.resolve("modules/chosen.properties");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "chosen= books , ,finance,\n", StandardCharsets.UTF_8);

        ModuleChoice choice = chosenModules().read();

        assertThat(choice.includes("books")).isTrue();
        assertThat(choice.includes("finance")).isTrue();
        assertThat(choice.includes("")).isFalse();
    }

    @Test
    void treatsAFileWithoutModulesAsNoChoice() throws IOException {
        Path file = homeAppFolder.resolve("modules/chosen.properties");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "chosen=\n", StandardCharsets.UTF_8);

        ModuleChoice choice = chosenModules().read();

        assertThat(choice.isMade()).isFalse();
        assertThat(choice.includes("books")).isTrue();
    }
}
