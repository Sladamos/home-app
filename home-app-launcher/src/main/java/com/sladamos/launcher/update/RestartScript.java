package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.List;

public class RestartScript {

    private static final String LINE_END = "\r\n";

    public String textFor(long processId, Path application) {
        String process = String.valueOf(processId);
        List<String> lines = List.of(
                "@echo off",
                "chcp 65001 >nul",
                ":wait",
                "tasklist /FI \"PID eq " + process + "\" /NH | find \"" + process + "\" >nul",
                "if not errorlevel 1 (",
                "  ping -n 2 127.0.0.1 >nul",
                "  goto wait",
                ")",
                "start \"\" \"" + application + "\"");
        return String.join(LINE_END, lines) + LINE_END;
    }
}
