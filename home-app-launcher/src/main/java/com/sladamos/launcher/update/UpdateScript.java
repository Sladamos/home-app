package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UpdateScript {

    private static final String LINE_END = "\r\n";
    private static final String REG = "\"%SystemRoot%\\System32\\reg.exe\"";
    private static final String MSIEXEC = "\"%SystemRoot%\\System32\\msiexec.exe\"";
    private static final String NEXT_SIGN_IN = "\"HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\RunOnce\"";
    private static final String MARK = " /v HomeAppUpdate";
    private static final String RESULT = ">\"%~dp0update-result.txt\" echo ";
    private static final String CANCELLED_BY_USER = "1602";
    private static final String RESTART_NEEDED = "3010";

    public String textFor(UpdateHandover handover) {
        List<String> lines = new ArrayList<>();
        lines.addAll(beginning(handover.process()));
        lines.addAll(installation(handover.installers().wanted()));
        lines.addAll(goingBack(handover.installers().kept()));
        lines.addAll(ending(handover.application()));
        lines.addAll(fileCheck(handover.application()));
        return String.join(LINE_END, lines) + LINE_END;
    }

    private List<String> beginning(HomeAppProcess process) {
        String processId = String.valueOf(process.id());
        return List.of(
                "@echo off",
                "chcp 65001 >nul",
                // A power cut in the middle leaves HomeApp without files; Windows runs this again at the next sign-in.
                REG + " add " + NEXT_SIGN_IN + MARK + " /t REG_SZ /d \"cmd.exe /c \\\"%~f0\\\"\" /f >nul",
                ":wait",
                "tasklist /FI \"PID eq " + processId + "\" /FI \"IMAGENAME eq " + process.imageName() + "\" /NH | find \""
                        + processId + "\" >nul",
                "if not errorlevel 1 (",
                "  ping -n 2 127.0.0.1 >nul",
                "  goto wait",
                ")",
                "set attempt=0");
    }

    private List<String> installation(Path installer) {
        return List.of(
                ":install",
                "set /a attempt+=1",
                MSIEXEC + " /i \"" + installer + "\" /passive /norestart /l*v \"%~dp0install-update.log\"",
                "set result=%errorlevel%",
                "if \"%result%\"==\"" + CANCELLED_BY_USER + "\" goto cancelled",
                "if \"%result%\"==\"0\" goto verify",
                "if \"%result%\"==\"" + RESTART_NEEDED + "\" goto verify",
                "goto retry",
                ":verify",
                "call :check",
                "if errorlevel 1 goto retry",
                RESULT + "installed",
                "goto done",
                ":retry",
                "if %attempt% lss 2 (",
                "  ping -n 6 127.0.0.1 >nul",
                "  goto install",
                ")",
                RESULT + "failed %result%");
    }

    private List<String> goingBack(Optional<Path> keptInstaller) {
        if (keptInstaller.isEmpty()) {
            return List.of("goto start");
        }
        return List.of(
                MSIEXEC + " /i \"" + keptInstaller.get() + "\" /passive /norestart /l*v \"%~dp0install-back.log\"",
                "call :check",
                "if errorlevel 1 goto start",
                "goto done");
    }

    private List<String> ending(Path application) {
        return List.of(
                ":cancelled",
                RESULT + "cancelled",
                ":done",
                REG + " delete " + NEXT_SIGN_IN + MARK + " /f >nul 2>nul",
                ":start",
                "start \"\" \"" + application + "\"",
                "exit /b 0");
    }

    private List<String> fileCheck(Path application) {
        Path applicationFolder = application.toAbsolutePath().getParent();
        Path appFolder = applicationFolder.resolve("app");
        Path javaLibrary = applicationFolder.resolve("runtime").resolve("bin").resolve("java.dll");
        List<String> needed = List.of(
                appFolder.resolve("HomeApp.cfg").toString(),
                appFolder + "\\*.jar",
                appFolder.resolve("lib") + "\\*.jar",
                javaLibrary.toString());
        List<String> lines = new ArrayList<>();
        lines.add(":check");
        needed.forEach(file -> lines.add("if not exist \"" + file + "\" exit /b 1"));
        lines.add("exit /b 0");
        return lines;
    }
}
