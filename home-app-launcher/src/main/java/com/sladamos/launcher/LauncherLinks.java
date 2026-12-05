package com.sladamos.launcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Properties;

public class LauncherLinks {

    private static final String LINKS = "/links.properties";

    private final Properties links = new Properties();

    public LauncherLinks() {
        try (InputStream input = LauncherLinks.class.getResourceAsStream(LINKS)) {
            if (input == null) {
                throw new IllegalStateException("HomeApp is missing " + LINKS);
            }
            links.load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + LINKS, exception);
        }
    }

    public URI supabaseDashboard() {
        return URI.create(links.getProperty("supabase-dashboard"));
    }
}
