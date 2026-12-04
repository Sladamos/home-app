package com.sladamos.launcher.setup;

import java.nio.file.Path;
import java.util.List;

public record ChosenConfig(List<Path> files, String profile, CloudSettings cloudSettings) {

    private static final String MAIN_FILE = "application.properties";

    public ChosenConfig {
        files = List.copyOf(files);
    }

    public boolean hasMainFile() {
        return files.stream().anyMatch(file -> file.getFileName().toString().equals(MAIN_FILE));
    }
}
