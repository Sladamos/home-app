package com.sladamos.core.shortcut;

import com.sladamos.core.shortcut.application.DesktopShortcut;
import com.sladamos.core.shortcut.infrastructure.FileDesktopShortcut;
import com.sladamos.core.shortcut.infrastructure.ShortcutPlace;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class TestDesktop {

    @Bean
    @Primary
    public DesktopShortcut testDesktopShortcut() {
        try {
            Path desktop = Files.createTempDirectory("desktop");
            ShortcutPlace shortcutPlace = new ShortcutPlace(() -> desktop, "HomeApp");
            return new FileDesktopShortcut(shortcutPlace, Path.of("HomeApp.exe"), new RecordedShortcutWriter());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
