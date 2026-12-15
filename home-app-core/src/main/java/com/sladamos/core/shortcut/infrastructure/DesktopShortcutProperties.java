package com.sladamos.core.shortcut.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.desktop-shortcut")
public record DesktopShortcutProperties(String application, String name, String system) {}
