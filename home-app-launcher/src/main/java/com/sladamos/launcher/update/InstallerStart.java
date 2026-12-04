package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class InstallerStart {

    private static final String SCRIPT_NAME = "install-update.cmd";

    private final Path updatesFolder;
    private final Path installedApplication;
    private final UpdateScript updateScript = new UpdateScript();

    public InstallerStart(Path updatesFolder, Path installedApplication) {
        this.updatesFolder = updatesFolder;
        this.installedApplication = installedApplication;
    }

    public void startAfterThisProgramEnds(Path installer) {
        long processId = ProcessHandle.current().pid();
        UpdateHandover handover = new UpdateHandover(processId, installer, installedApplication);
        Path script = updatesFolder.resolve(SCRIPT_NAME);
        try {
            Files.writeString(script, updateScript.textFor(handover), StandardCharsets.UTF_8);
            new ProcessBuilder("cmd.exe", "/c", script.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not start the installer " + installer, exception);
        }
    }
}
