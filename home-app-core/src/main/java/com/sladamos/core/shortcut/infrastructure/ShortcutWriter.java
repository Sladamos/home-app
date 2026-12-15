package com.sladamos.core.shortcut.infrastructure;

import java.nio.file.Path;

public interface ShortcutWriter {

    void write(Path shortcutFile, Path application);
}
