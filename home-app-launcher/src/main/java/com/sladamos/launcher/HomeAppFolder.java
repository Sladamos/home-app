package com.sladamos.launcher;

import java.nio.file.Path;

public record HomeAppFolder(Path path) {

    public Path lockFile() {
        return path.resolve("instance.lock");
    }

    public Path addressFile() {
        return path.resolve("instance.address");
    }

    public Path runMarkerFile() {
        return path.resolve("instance.running");
    }

    public Path crashFolder() {
        return logFolder().resolve("crashes");
    }

    public Path logFolder() {
        return path.resolve("logs");
    }

    public Path configFolder() {
        return path.resolve("config");
    }

    public Path dataFolder() {
        return path.resolve("data");
    }

    public Path modulesFolder() {
        return path.resolve("modules");
    }

    public Path chosenModulesFile() {
        return modulesFolder().resolve("chosen.properties");
    }

    public Path updatesFolder() {
        return path.resolve("updates");
    }
}
