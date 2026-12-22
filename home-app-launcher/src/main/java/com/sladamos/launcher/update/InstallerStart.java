package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class InstallerStart {

    private static final String SCRIPT_NAME = "install-update.cmd";

    private final Path updatesFolder;
    private final Path installedApplication;
    private final UpdateScript updateScript = new UpdateScript();
    private final LastInstallation lastInstallation;

    public InstallerStart(Path updatesFolder, Path installedApplication) {
        this.updatesFolder = updatesFolder;
        this.installedApplication = installedApplication;
        this.lastInstallation = new LastInstallation(updatesFolder);
    }

    public InstallationOutcome lastInstallation() {
        return lastInstallation.outcome();
    }

    public void startAfterThisProgramEnds(UpdateInstallers installers) {
        ProcessHandle current = ProcessHandle.current();
        HomeAppProcess process = new HomeAppProcess(current.pid(), imageNameOf(current));
        UpdateHandover handover = new UpdateHandover(process, installers, installedApplication);
        Path script = updatesFolder.resolve(SCRIPT_NAME);
        try {
            Files.writeString(script, updateScript.textFor(handover), StandardCharsets.UTF_8);
            new ProcessBuilder("cmd.exe", "/c", script.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not start the installer " + installers.wanted(), exception);
        }
    }

    private String imageNameOf(ProcessHandle process) {
        Optional<String> command = process.info().command();
        String installedName = installedApplication.getFileName().toString();
        return command.map(Path::of)
                .map(Path::getFileName)
                .map(Path::toString)
                .orElse(installedName);
    }
}
