package com.sladamos.launcher.update;

import java.util.List;

public class UpdateScript {

    private static final String LINE_END = "\r\n";

    public String textFor(UpdateHandover handover) {
        String processId = String.valueOf(handover.process().id());
        List<String> lines = List.of(
                "@echo off",
                "chcp 65001 >nul",
                ":wait",
                "tasklist /FI \"PID eq " + processId + "\" /NH | find \"" + processId + "\" >nul",
                "if not errorlevel 1 (",
                "  ping -n 2 127.0.0.1 >nul",
                "  goto wait",
                ")",
                "msiexec /i \"" + handover.installers().wanted() + "\" /passive /norestart",
                "start \"\" \"" + handover.application() + "\"");
        return String.join(LINE_END, lines) + LINE_END;
    }
}
