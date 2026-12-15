package com.sladamos.core.shortcut.infrastructure;

import java.nio.file.Path;
import java.util.Map;

public class WindowsShortcutWriter implements ShortcutWriter {

    private static final String SCRIPT =
            """
            $shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut($env:HOME_APP_SHORTCUT)
            $shortcut.TargetPath = $env:HOME_APP_APPLICATION
            $shortcut.WorkingDirectory = $env:HOME_APP_FOLDER
            $shortcut.IconLocation = $env:HOME_APP_APPLICATION
            $shortcut.Save()
            """;

    private final PowerShell powerShell;

    public WindowsShortcutWriter(PowerShell powerShell) {
        this.powerShell = powerShell;
    }

    @Override
    public void write(Path shortcutFile, Path application) {
        Path applicationFolder = application.toAbsolutePath().getParent();
        Map<String, String> values = Map.of(
                "HOME_APP_SHORTCUT", shortcutFile.toString(),
                "HOME_APP_APPLICATION", application.toString(),
                "HOME_APP_FOLDER", applicationFolder.toString());
        powerShell.run(SCRIPT, values);
    }
}
