package com.sladamos.launcher.update;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Properties;

public class UpdateSettingsReader {

    private static final String SETTINGS = "/updates.properties";

    public UpdateSettings read() {
        Properties properties = new Properties();
        try (InputStream input = UpdateSettingsReader.class.getResourceAsStream(SETTINGS)) {
            if (input == null) {
                throw new IllegalStateException("HomeApp is missing " + SETTINGS);
            }
            properties.load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + SETTINGS, exception);
        }
        URI releases = URI.create(properties.getProperty("releases"));
        ReleaseSource releaseSource = new ReleaseSource(releases, properties.getProperty("tag-prefix"));
        return new UpdateSettings(releaseSource, properties.getProperty("signer-thumbprint"));
    }
}
