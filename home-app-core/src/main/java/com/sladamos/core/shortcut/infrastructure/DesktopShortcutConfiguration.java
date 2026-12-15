package com.sladamos.core.shortcut.infrastructure;

import com.sladamos.core.shortcut.application.DesktopShortcut;
import java.nio.file.Path;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(DesktopShortcutProperties.class)
public class DesktopShortcutConfiguration {

    private static final String WINDOWS = "Windows";

    @Bean
    public DesktopShortcut desktopShortcut(DesktopShortcutProperties desktopShortcutProperties) {
        String application = desktopShortcutProperties.application();
        String system = desktopShortcutProperties.system();
        if (application == null || application.isBlank() || system == null || !system.startsWith(WINDOWS)) {
            return new NoDesktopShortcut();
        }
        PowerShell powerShell = new PowerShell();
        ShortcutPlace shortcutPlace =
                new ShortcutPlace(new WindowsDesktopFolder(powerShell), desktopShortcutProperties.name());
        return new FileDesktopShortcut(shortcutPlace, Path.of(application), new WindowsShortcutWriter(powerShell));
    }
}
