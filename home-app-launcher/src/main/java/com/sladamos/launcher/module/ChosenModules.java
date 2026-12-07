package com.sladamos.launcher.module;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class ChosenModules {

    private static final String CHOSEN = "chosen";
    private static final String SEPARATOR = ",";

    private final Path file;

    public ChosenModules(Path file) {
        this.file = file;
    }

    public ModuleChoice read() {
        if (!Files.exists(file)) {
            return new ModuleChoice(Optional.empty());
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the chosen modules from " + file, exception);
        }
        String chosen = properties.getProperty(CHOSEN, "");
        Set<String> chosenIds = Arrays.stream(chosen.split(SEPARATOR))
                .map(String::strip)
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toSet());
        Optional<Set<String>> madeChoice = chosenIds.isEmpty() ? Optional.empty() : Optional.of(chosenIds);
        return new ModuleChoice(madeChoice);
    }

    public void remember(Set<String> chosenIds) {
        Properties properties = new Properties();
        properties.setProperty(CHOSEN, String.join(SEPARATOR, new TreeSet<>(chosenIds)));
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, null);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not remember the chosen modules in " + file, exception);
        }
    }
}
