package com.sladamos.launcher;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class DesktopButtons {

    private static final Insets BUTTON_PADDING = new Insets(8, 18, 8, 18);
    private static final int TEXT_WIDTH = 320;

    public static final HighlightColors QUIET = new HighlightColors(DesktopPalette.QUIET_HOVER, DesktopPalette.OUTLINE);
    public static final HighlightColors ACCENT =
            new HighlightColors(DesktopPalette.ACCENT, DesktopPalette.ACCENT_HOVER);

    public JComponent button(DesktopButton desktopButton, HighlightColors colors) {
        HighlightBorder highlightBorder = new HighlightBorder(BUTTON_PADDING, colors);
        ClickableArea clickableArea = new ClickableArea(highlightBorder, desktopButton.onClick());
        JPanel button = clickableArea.panel();
        button.setLayout(new BorderLayout());
        button.add(label(desktopButton.text(), DesktopPalette.ITEM_FONT), BorderLayout.CENTER);
        return button;
    }

    public JLabel label(String text, Font font) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(DesktopPalette.TEXT);
        return label;
    }

    public String wrapped(String text) {
        return wrappedHtml(escaped(text));
    }

    public String escaped(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
    }

    public String wrappedHtml(String html) {
        return "<html><div style='width:" + TEXT_WIDTH + "px'>" + html + "</div></html>";
    }
}
