package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LastInstallation {

    private static final Logger log = LoggerFactory.getLogger(LastInstallation.class);
    private static final String RESULT_FILE = "update-result.txt";

    private final Path updatesFolder;

    public LastInstallation(Path updatesFolder) {
        this.updatesFolder = updatesFolder;
    }

    public InstallationOutcome outcome() {
        Path resultFile = updatesFolder.resolve(RESULT_FILE);
        if (Files.notExists(resultFile)) {
            return InstallationOutcome.NONE;
        }
        try {
            String result = Files.readString(resultFile, StandardCharsets.UTF_8).strip();
            Files.delete(resultFile);
            log.info("The last update ended with: {}", result);
            return outcomeOf(result);
        } catch (IOException exception) {
            log.warn("Could not read how the last update ended from {}", resultFile, exception);
            return InstallationOutcome.NONE;
        }
    }

    private InstallationOutcome outcomeOf(String result) {
        String word = result.split("\\s+", 2)[0];
        return switch (word) {
            case "installed" -> InstallationOutcome.INSTALLED;
            case "failed" -> InstallationOutcome.FAILED;
            case "cancelled" -> InstallationOutcome.CANCELLED;
            default -> InstallationOutcome.NONE;
        };
    }
}
