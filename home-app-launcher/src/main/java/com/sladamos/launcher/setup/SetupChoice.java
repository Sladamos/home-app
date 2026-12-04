package com.sladamos.launcher.setup;

public record SetupChoice(String glyph, String title, String description, Runnable onSelect) {}
