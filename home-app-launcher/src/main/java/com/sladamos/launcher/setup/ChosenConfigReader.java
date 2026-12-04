package com.sladamos.launcher.setup;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChosenConfigReader {

    private static final Pattern PROFILE_FILE = Pattern.compile("^application-([A-Za-z0-9_-]+)[.]properties$");
    private static final String MAIN_FILE = "application.properties";
    private static final String ACTIVE_PROFILE = "spring.profiles.active";

    public ChosenConfig read(List<Path> files) {
        boolean onlyConfigFiles = !files.isEmpty() && files.stream().allMatch(this::isConfigFile);
        if (!onlyConfigFiles) {
            throw new SetupProblemException(CheckOutcome.NOT_CONFIG_FILES);
        }
        Properties mainProperties = files.stream()
                .filter(file -> nameOf(file).equals(MAIN_FILE))
                .findFirst()
                .map(this::propertiesOf)
                .orElseGet(Properties::new);
        List<String> profiles =
                files.stream().map(this::profileOf).flatMap(Optional::stream).toList();
        String activeProfile = mainProperties.getProperty(ACTIVE_PROFILE, "").strip();
        String profile = activeProfile.isEmpty() && profiles.size() == 1 ? profiles.getFirst() : activeProfile;
        Optional<Path> profileFile = files.stream()
                .filter(file -> profileOf(file).filter(profile::equals).isPresent())
                .findFirst();
        if (profileFile.isEmpty()) {
            throw new SetupProblemException(CheckOutcome.NO_CLOUD_PROFILE);
        }
        Properties profileProperties = propertiesOf(profileFile.get());
        return new ChosenConfig(files, profile, cloudSettingsOf(profileProperties));
    }

    private CloudSettings cloudSettingsOf(Properties properties) {
        DatabaseSettings database = new DatabaseSettings(
                properties.getProperty("spring.datasource.url", ""),
                properties.getProperty("spring.datasource.username", ""),
                properties.getProperty("spring.datasource.password", ""));
        CoverStorageSettings coverStorage = new CoverStorageSettings(
                properties.getProperty("books.covers.s3.endpoint", ""),
                properties.getProperty("books.covers.s3.region", ""),
                properties.getProperty("books.covers.s3.bucket", ""),
                properties.getProperty("books.covers.s3.access-key-id", ""),
                properties.getProperty("books.covers.s3.secret-access-key", ""));
        boolean coversInCloud =
                properties.getProperty("books.covers.storage", "").strip().equals("s3");
        return new CloudSettings(database, coverStorage, coversInCloud);
    }

    private boolean isConfigFile(Path file) {
        return nameOf(file).equals(MAIN_FILE) || profileOf(file).isPresent();
    }

    private Optional<String> profileOf(Path file) {
        Matcher profileFile = PROFILE_FILE.matcher(nameOf(file));
        return profileFile.matches() ? Optional.of(profileFile.group(1)) : Optional.empty();
    }

    private String nameOf(Path file) {
        return file.getFileName().toString();
    }

    private Properties propertiesOf(Path file) {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
            return properties;
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + file, exception);
        }
    }
}
