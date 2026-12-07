package com.sladamos.launcher.module;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;

public class ModuleDescriptionReader {

    private static final Pattern MODULE_ID = Pattern.compile("^[a-z][a-z0-9-]{0,30}$");

    private final AppVersionReader appVersionReader = new AppVersionReader();

    public Optional<ModuleDescription> read(String text) {
        Properties description = new Properties();
        try {
            description.load(new StringReader(text));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
        String id = description.getProperty("id", "").strip();
        Optional<AppVersion> version = appVersionReader.read(description.getProperty("version", ""));
        Optional<AppVersion> requiredCore = appVersionReader.read(description.getProperty("requires-core", ""));
        if (!MODULE_ID.matcher(id).matches() || version.isEmpty() || requiredCore.isEmpty()) {
            return Optional.empty();
        }
        String polishName = description.getProperty("name.pl", id).strip();
        String englishName = description.getProperty("name.en", id).strip();
        ModuleNames names = new ModuleNames(polishName, englishName);
        return Optional.of(new ModuleDescription(id, version.get(), requiredCore.get(), names));
    }
}
