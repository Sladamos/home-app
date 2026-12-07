package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.ClickableArea;
import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import com.sladamos.launcher.HighlightBorder;
import com.sladamos.launcher.WindowsGlyphs;
import java.awt.BorderLayout;
import java.awt.Insets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class ModuleRows {

    private static final float GLYPH_SIZE = 18f;
    private static final Insets ROW_PADDING = new Insets(10, 14, 10, 14);
    private static final String CHECKED_GLYPH = "";
    private static final String UNCHECKED_GLYPH = "";
    private static final double MEGABYTE = 1024.0 * 1024.0;

    private final ResourceBundle texts;
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final WindowsGlyphs windowsGlyphs = new WindowsGlyphs();
    private final Locale locale = Locale.getDefault();

    public ModuleRows(ResourceBundle texts) {
        this.texts = texts;
    }

    public JComponent rowsFor(ModuleSelection moduleSelection, Runnable onChange) {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        moduleSelection.options().forEach(option -> {
            JComponent row = row(new ModuleRow(option, moduleSelection, onChange));
            row.setAlignmentX(0f);
            column.add(row);
        });
        return column;
    }

    private JComponent row(ModuleRow moduleRow) {
        ModuleOption option = moduleRow.option();
        JLabel glyph = new JLabel(glyphOf(moduleRow));
        glyph.setFont(windowsGlyphs.font(GLYPH_SIZE));
        glyph.setVerticalAlignment(SwingConstants.TOP);
        glyph.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 14));
        JLabel name = desktopButtons.label(option.names().in(locale), DesktopPalette.ITEM_FONT);
        JLabel detail = desktopButtons.label(detailOf(option), DesktopPalette.SMALL_FONT);
        detail.setForeground(option.available() ? DesktopPalette.MUTED : DesktopPalette.DANGER);
        glyph.setForeground(option.available() ? DesktopPalette.TEXT : DesktopPalette.MUTED);
        name.setForeground(option.available() ? DesktopPalette.TEXT : DesktopPalette.MUTED);
        Runnable toggle = () -> {
            ModuleSelection moduleSelection = moduleRow.moduleSelection();
            moduleSelection.check(option.id(), !moduleSelection.isChecked(option.id()));
            glyph.setText(glyphOf(moduleRow));
            moduleRow.onChange().run();
        };
        JPanel row = rowPanel(option.available(), toggle);
        JPanel words = new JPanel(new BorderLayout());
        words.setOpaque(false);
        words.add(name, BorderLayout.NORTH);
        words.add(detail, BorderLayout.CENTER);
        row.add(glyph, BorderLayout.WEST);
        row.add(words, BorderLayout.CENTER);
        JPanel spaced = new JPanel(new BorderLayout());
        spaced.setOpaque(false);
        spaced.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        spaced.add(row, BorderLayout.CENTER);
        return spaced;
    }

    private JPanel rowPanel(boolean available, Runnable toggle) {
        if (!available) {
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(
                    ROW_PADDING.top, ROW_PADDING.left, ROW_PADDING.bottom, ROW_PADDING.right));
            return row;
        }
        HighlightBorder highlightBorder = new HighlightBorder(ROW_PADDING, DesktopButtons.QUIET);
        ClickableArea clickableArea = new ClickableArea(highlightBorder, toggle);
        JPanel row = clickableArea.panel();
        row.setLayout(new BorderLayout());
        return row;
    }

    private String glyphOf(ModuleRow moduleRow) {
        String id = moduleRow.option().id();
        return moduleRow.moduleSelection().isChecked(id) ? CHECKED_GLYPH : UNCHECKED_GLYPH;
    }

    private String detailOf(ModuleOption option) {
        if (!option.available()) {
            return MessageFormat.format(
                    texts.getString("modules.needsCore"), option.requiredCore().text());
        }
        if (option.installedVersion().isPresent()) {
            String version = option.installedVersion().get().text();
            return MessageFormat.format(texts.getString("modules.installed"), version);
        }
        String megabytes = String.format(locale, "%.1f", option.downloadBytes() / MEGABYTE);
        return MessageFormat.format(texts.getString("modules.download"), megabytes);
    }

    private record ModuleRow(ModuleOption option, ModuleSelection moduleSelection, Runnable onChange) {}
}
