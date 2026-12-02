package com.sladamos.launcher;

public record TrayMenuItem(String glyph, String label, Runnable action) {}
