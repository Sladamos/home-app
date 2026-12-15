package com.sladamos.core.shortcut;

import com.sladamos.core.shortcut.infrastructure.ShortcutWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RecordedShortcutWriter implements ShortcutWriter {

    public final List<Path> written = new ArrayList<>();
    public Path application;

    @Override
    public void write(Path shortcutFile, Path application) {
        written.add(shortcutFile);
        this.application = application;
        try {
            Files.writeString(shortcutFile, application.toString());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
