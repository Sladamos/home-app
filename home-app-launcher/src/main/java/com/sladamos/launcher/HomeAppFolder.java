package com.sladamos.launcher;

import java.nio.file.Path;

public record HomeAppFolder(Path path) {

    public Path lockFile() {
        return path.resolve("instance.lock");
    }

    public Path addressFile() {
        return path.resolve("instance.address");
    }

    public Path booksLogFolder() {
        return path.resolveSibling("HomeAppBooks").resolve("logs");
    }
}
