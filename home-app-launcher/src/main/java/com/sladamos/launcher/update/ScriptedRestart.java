package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ScriptedRestart implements ApplicationRestart {

    private static final String SCRIPT_NAME = "restart.cmd";

    private final UpdatePlaces updatePlaces;
    private final RestartScript restartScript = new RestartScript();

    public ScriptedRestart(UpdatePlaces updatePlaces) {
        this.updatePlaces = updatePlaces;
    }

    @Override
    public void startAgainAfterThisProgramEnds() {
        long processId = ProcessHandle.current().pid();
        Path script = updatePlaces.updatesFolder().resolve(SCRIPT_NAME);
        String text = restartScript.textFor(processId, updatePlaces.installedApplication());
        try {
            Files.createDirectories(updatePlaces.updatesFolder());
            Files.writeString(script, text, StandardCharsets.UTF_8);
            new ProcessBuilder("cmd.exe", "/c", script.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not prepare starting HomeApp again", exception);
        }
    }
}
