package com.sladamos.core.shortcut.infrastructure;

import com.sladamos.core.shortcut.application.DesktopShortcut;
import com.sladamos.core.shortcut.application.DesktopShortcutUnavailableException;

public class NoDesktopShortcut implements DesktopShortcut {

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public boolean onDesktop() {
        return false;
    }

    @Override
    public void put() {
        throw new DesktopShortcutUnavailableException();
    }

    @Override
    public void remove() {
        throw new DesktopShortcutUnavailableException();
    }
}
