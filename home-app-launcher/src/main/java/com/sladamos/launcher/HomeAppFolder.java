package com.sladamos.launcher;

import java.nio.file.Path;

public record HomeAppFolder(Path path) {

    public Path lockFile() {
        return path.resolve("instance.lock");
    }

    public Path addressFile() {
        return path.resolve("instance.address");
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

    public Path updatesFolder() {
        return path.resolve("updates");
    }
}
