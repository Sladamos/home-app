package com.sladamos.launcher;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.List;

public class WindowsGlyphs {

    public Font font(float size) {
        GraphicsEnvironment graphicsEnvironment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        List<String> installedFonts = List.of(graphicsEnvironment.getAvailableFontFamilyNames());
        boolean fluentInstalled = installedFonts.contains(DesktopPalette.GLYPH_FONT);
        String family = fluentInstalled ? DesktopPalette.GLYPH_FONT : DesktopPalette.FALLBACK_GLYPH_FONT;
        Font glyphFont = new Font(family, Font.PLAIN, 1);
        return glyphFont.deriveFont(size);
    }
}
