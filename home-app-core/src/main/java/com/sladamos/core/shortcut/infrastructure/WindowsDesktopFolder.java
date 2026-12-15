package com.sladamos.core.shortcut.infrastructure;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class WindowsDesktopFolder implements DesktopFolder {

    private static final String SCRIPT = "[Environment]::GetFolderPath('Desktop')";

    private final PowerShell powerShell;
    private final AtomicReference<Path> foundDesktop = new AtomicReference<>();

    public WindowsDesktopFolder(PowerShell powerShell) {
        this.powerShell = powerShell;
    }

    @Override
    public Path path() {
        return foundDesktop.updateAndGet(found -> found != null ? found : find());
    }

    private Path find() {
        String desktop = powerShell.run(SCRIPT, Map.of());
        return Path.of(desktop);
    }
}
