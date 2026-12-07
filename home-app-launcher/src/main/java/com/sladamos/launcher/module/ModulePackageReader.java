package com.sladamos.launcher.module;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModulePackageReader {

    public static final String DESCRIPTION_FILE = "module.properties";

    private static final Logger log = LoggerFactory.getLogger(ModulePackageReader.class);

    private final ModuleDescriptionReader moduleDescriptionReader = new ModuleDescriptionReader();

    public Optional<ModulePackage> read(Path folder) {
        Path descriptionFile = folder.resolve(DESCRIPTION_FILE);
        String text;
        try {
            text = Files.readString(descriptionFile, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            log.warn("Skipping the module in {}: {}", folder, exception.getMessage());
            return Optional.empty();
        }
        Optional<ModuleDescription> description = moduleDescriptionReader.read(text);
        if (description.isEmpty()) {
            log.warn("Skipping the module in {}: its description is incomplete", folder);
            return Optional.empty();
        }
        ModuleDescription found = description.get();
        return Optional.of(new ModulePackage(found.names(), found.id(), found.version(), found.requiredCore(), folder));
    }
}
