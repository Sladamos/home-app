package com.sladamos.launcher.setup;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ConfigFiles {

    public static final String CLOUD_PROFILE = "cloud-eu";

    private static final String LOCAL_PROFILE = "local";
    private static final String MAIN_FILE = "application.properties";
    private static final String ACTIVE_PROFILE = "spring.profiles.active";

    private final Path configFolder;
    private final PropertiesText propertiesText = new PropertiesText();

    public ConfigFiles(Path configFolder) {
        this.configFolder = configFolder;
    }

    public void writeLocal() {
        write(MAIN_FILE, propertiesText.lineOf(ACTIVE_PROFILE, LOCAL_PROFILE));
    }

    public void writeCloud(CloudSettings cloudSettings) {
        DatabaseSettings database = cloudSettings.database();
        CoverStorageSettings coverStorage = cloudSettings.coverStorage();
        String cloudProperties = propertiesText.lineOf("spring.datasource.url", database.url())
                + propertiesText.lineOf("spring.datasource.driverClassName", "org.postgresql.Driver")
                + propertiesText.lineOf("spring.datasource.username", database.username())
                + propertiesText.lineOf("spring.datasource.password", database.password())
                + propertiesText.lineOf("books.covers.storage", "s3")
                + propertiesText.lineOf("books.covers.s3.endpoint", coverStorage.endpoint())
                + propertiesText.lineOf("books.covers.s3.region", coverStorage.region())
                + propertiesText.lineOf("books.covers.s3.bucket", coverStorage.bucket())
                + propertiesText.lineOf("books.covers.s3.access-key-id", coverStorage.accessKeyId())
                + propertiesText.lineOf("books.covers.s3.secret-access-key", coverStorage.secretAccessKey());
        write("application-" + CLOUD_PROFILE + ".properties", cloudProperties);
        write(MAIN_FILE, propertiesText.lineOf(ACTIVE_PROFILE, CLOUD_PROFILE));
    }

    public void copyChosen(ChosenConfig chosenConfig) {
        try {
            Files.createDirectories(configFolder);
            for (Path file : chosenConfig.files()) {
                Path target = configFolder.resolve(file.getFileName().toString());
                Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not copy the configuration to " + configFolder, exception);
        }
        if (!chosenConfig.hasMainFile()) {
            write(MAIN_FILE, propertiesText.lineOf(ACTIVE_PROFILE, chosenConfig.profile()));
        }
    }

    private void write(String fileName, String content) {
        try {
            Files.createDirectories(configFolder);
            Files.writeString(configFolder.resolve(fileName), content, StandardCharsets.ISO_8859_1);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not write " + fileName + " to " + configFolder, exception);
        }
    }
}
