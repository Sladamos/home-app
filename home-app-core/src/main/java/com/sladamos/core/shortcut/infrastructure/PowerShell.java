package com.sladamos.core.shortcut.infrastructure;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class PowerShell {

    private static final List<String> COMMAND =
            List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", "-");

    public String run(String script, Map<String, String> values) {
        ProcessBuilder processBuilder = new ProcessBuilder(COMMAND).redirectErrorStream(true);
        processBuilder.environment().putAll(values);
        try {
            Process process = processBuilder.start();
            process.getOutputStream().write(script.getBytes(StandardCharsets.UTF_8));
            process.getOutputStream().close();
            InputStream output = process.getInputStream();
            String answer = new String(output.readAllBytes(), StandardCharsets.UTF_8).trim();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IllegalStateException("PowerShell failed: " + answer);
            }
            return answer;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("PowerShell was interrupted", exception);
        }
    }
}
