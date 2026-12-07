package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.module.ModuleDescription;
import com.sladamos.launcher.module.ModuleDescriptionReader;
import com.sladamos.launcher.update.SmallDownload;
import com.sladamos.launcher.update.UpdateFailedException;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleDescriptionSource {

    private static final Logger log = LoggerFactory.getLogger(ModuleDescriptionSource.class);

    private final SmallDownload smallDownload;
    private final ModuleDescriptionReader moduleDescriptionReader = new ModuleDescriptionReader();

    public ModuleDescriptionSource(SmallDownload smallDownload) {
        this.smallDownload = smallDownload;
    }

    public Optional<ModuleDescription> describe(ModuleRelease release) {
        Optional<URI> address = release.description();
        if (address.isEmpty()) {
            return Optional.empty();
        }
        byte[] content;
        try {
            content = smallDownload.fetch(address.get());
        } catch (UpdateFailedException exception) {
            log.warn("Could not read about the module {}: {}", release.moduleId(), exception.getMessage());
            return Optional.empty();
        }
        Optional<ModuleDescription> description =
                moduleDescriptionReader.read(new String(content, StandardCharsets.UTF_8));
        return description.filter(found -> describes(found, release));
    }

    private boolean describes(ModuleDescription description, ModuleRelease release) {
        return description.id().equals(release.moduleId())
                && description.version().equals(release.version());
    }
}
