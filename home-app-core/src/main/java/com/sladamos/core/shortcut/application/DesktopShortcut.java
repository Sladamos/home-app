package com.sladamos.core.shortcut.application;

public interface DesktopShortcut {

    boolean available();

    boolean onDesktop();

    void put();

    void remove();
}
