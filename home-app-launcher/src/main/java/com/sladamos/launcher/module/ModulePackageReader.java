package com.sladamos.launcher.module;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModulePackageReader {

    public static final String DESCRIPTION_FILE = "module.properties";

    private static final Logger log = LoggerFactory.getLogger(ModulePackageReader.class);
    private static final Pattern MODULE_ID = Pattern.compile("^[a-z][a-z0-9-]{0,30}$");

    private final AppVersionReader appVersionReader = new AppVersionReader();

    public Optional<ModulePackage> read(Path folder) {
        Path descriptionFile = folder.resolve(DESCRIPTION_FILE);
        Properties description = new Properties();
        try (Reader reader = Files.newBufferedReader(descriptionFile, StandardCharsets.UTF_8)) {
            description.load(reader);
        } catch (IOException exception) {
            log.warn("Skipping the module in {}: {}", folder, exception.getMessage());
            return Optional.empty();
        }
        String id = description.getProperty("id", "").strip();
        Optional<AppVersion> version = appVersionReader.read(description.getProperty("version", ""));
        Optional<AppVersion> requiredCore = appVersionReader.read(description.getProperty("requires-core", ""));
        if (!MODULE_ID.matcher(id).matches() || version.isEmpty() || requiredCore.isEmpty()) {
            log.warn("Skipping the module in {}: its description is incomplete", folder);
            return Optional.empty();
        }
        String polishName = description.getProperty("name.pl", id).strip();
        String englishName = description.getProperty("name.en", id).strip();
        ModuleNames names = new ModuleNames(polishName, englishName);
        return Optional.of(new ModulePackage(names, id, version.get(), requiredCore.get(), folder));
    }
}
