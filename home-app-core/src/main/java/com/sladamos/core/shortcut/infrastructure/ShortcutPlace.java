package com.sladamos.core.shortcut.infrastructure;

import java.nio.file.Path;

public record ShortcutPlace(DesktopFolder desktopFolder, String name) {

    private static final String SHORTCUT_EXTENSION = ".lnk";

    public Path shortcutFile() {
        Path desktop = desktopFolder.path();
        return desktop.resolve(name + SHORTCUT_EXTENSION);
    }
}
