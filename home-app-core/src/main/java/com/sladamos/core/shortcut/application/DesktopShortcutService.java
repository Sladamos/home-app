package com.sladamos.core.shortcut.application;

import org.springframework.stereotype.Service;

@Service
public class DesktopShortcutService {

    private final DesktopShortcut desktopShortcut;

    public DesktopShortcutService(DesktopShortcut desktopShortcut) {
        this.desktopShortcut = desktopShortcut;
    }

    public DesktopShortcutView shortcut() {
        return new DesktopShortcutView(desktopShortcut.available(), desktopShortcut.onDesktop());
    }

    public DesktopShortcutView put() {
        desktopShortcut.put();
        return shortcut();
    }

    public void remove() {
        desktopShortcut.remove();
    }
}
