package com.sladamos.core.shortcut.infrastructure;

import com.sladamos.core.shortcut.application.DesktopShortcut;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class FileDesktopShortcut implements DesktopShortcut {

    private final ShortcutPlace shortcutPlace;
    private final Path application;
    private final ShortcutWriter shortcutWriter;

    public FileDesktopShortcut(ShortcutPlace shortcutPlace, Path application, ShortcutWriter shortcutWriter) {
        this.shortcutPlace = shortcutPlace;
        this.application = application;
        this.shortcutWriter = shortcutWriter;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean onDesktop() {
        Path shortcutFile = shortcutPlace.shortcutFile();
        return Files.exists(shortcutFile);
    }

    @Override
    public void put() {
        Path shortcutFile = shortcutPlace.shortcutFile();
        if (!Files.exists(shortcutFile)) {
            shortcutWriter.write(shortcutFile, application);
        }
    }

    @Override
    public void remove() {
        Path shortcutFile = shortcutPlace.shortcutFile();
        try {
            Files.deleteIfExists(shortcutFile);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
