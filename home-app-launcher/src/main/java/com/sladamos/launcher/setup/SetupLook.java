package com.sladamos.launcher.setup;

import com.sladamos.launcher.ClickableArea;
import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import com.sladamos.launcher.HighlightBorder;
import com.sladamos.launcher.WindowsGlyphs;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;

public class SetupLook {

    private static final float GLYPH_SIZE = 22f;
    private static final Insets CHOICE_PADDING = new Insets(12, 14, 12, 14);
    private static final int FIELD_COLUMNS = 28;

    private final DesktopButtons desktopButtons = new DesktopButtons();

    public JPanel panelOf(SetupPage setupPage) {
        JLabel title = desktopButtons.label(setupPage.title(), DesktopPalette.TITLE_FONT);
        JLabel subtitle = desktopButtons.label(desktopButtons.wrapped(setupPage.subtitle()), DesktopPalette.BODY_FONT);
        subtitle.setForeground(DesktopPalette.MUTED);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 14, 0));
        JPanel heading = transparent(new BorderLayout());
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);
        JPanel page = transparent(new BorderLayout());
        page.add(heading, BorderLayout.NORTH);
        page.add(setupPage.body(), BorderLayout.CENTER);
        page.add(setupPage.footer(), BorderLayout.SOUTH);
        return page;
    }

    public JComponent choices(List<SetupChoice> setupChoices) {
        JPanel column = transparent(null);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        setupChoices.forEach(setupChoice -> {
            JComponent choice = choice(setupChoice);
            choice.setAlignmentX(0f);
            column.add(choice);
        });
        return column;
    }

    public JPanel footer(JLabel status, List<JComponent> buttons) {
        status.setFont(DesktopPalette.SMALL_FONT);
        status.setBorder(BorderFactory.createEmptyBorder(14, 0, 10, 0));
        JPanel buttonRow = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.forEach(buttonRow::add);
        JPanel footer = transparent(new BorderLayout());
        footer.add(status, BorderLayout.NORTH);
        footer.add(buttonRow, BorderLayout.SOUTH);
        return footer;
    }

    public JTextField textField() {
        JTextField textField = new JTextField(FIELD_COLUMNS);
        styled(textField);
        return textField;
    }

    public JPasswordField passwordField() {
        JPasswordField passwordField = new JPasswordField(FIELD_COLUMNS);
        styled(passwordField);
        return passwordField;
    }

    public JComponent labelled(String label, JComponent field) {
        JLabel caption = desktopButtons.label(label, DesktopPalette.SMALL_FONT);
        caption.setForeground(DesktopPalette.MUTED);
        caption.setBorder(BorderFactory.createEmptyBorder(8, 0, 4, 0));
        JPanel labelled = transparent(new BorderLayout());
        labelled.add(caption, BorderLayout.NORTH);
        labelled.add(field, BorderLayout.CENTER);
        labelled.setAlignmentX(0f);
        return labelled;
    }

    public JLabel sectionTitle(String text) {
        JLabel sectionTitle = desktopButtons.label(text, DesktopPalette.ITEM_FONT);
        sectionTitle.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        sectionTitle.setAlignmentX(0f);
        return sectionTitle;
    }

    public JPanel transparent(LayoutManager layoutManager) {
        JPanel panel = new JPanel(layoutManager);
        panel.setOpaque(false);
        return panel;
    }

    private JComponent choice(SetupChoice setupChoice) {
        HighlightBorder highlightBorder = new HighlightBorder(CHOICE_PADDING, DesktopButtons.QUIET);
        ClickableArea clickableArea = new ClickableArea(highlightBorder, setupChoice.onSelect());
        JPanel choice = clickableArea.panel();
        choice.setLayout(new BorderLayout());
        JLabel glyph = new JLabel(setupChoice.glyph());
        glyph.setFont(new WindowsGlyphs().font(GLYPH_SIZE));
        glyph.setForeground(DesktopPalette.TEXT);
        glyph.setVerticalAlignment(SwingConstants.TOP);
        glyph.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 14));
        JLabel title = desktopButtons.label(setupChoice.title(), DesktopPalette.ITEM_FONT);
        JLabel description =
                desktopButtons.label(desktopButtons.wrapped(setupChoice.description()), DesktopPalette.SMALL_FONT);
        description.setForeground(DesktopPalette.MUTED);
        JPanel texts = transparent(new BorderLayout());
        texts.add(title, BorderLayout.NORTH);
        texts.add(description, BorderLayout.CENTER);
        choice.add(glyph, BorderLayout.WEST);
        choice.add(texts, BorderLayout.CENTER);
        JPanel spaced = transparent(new BorderLayout());
        spaced.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        spaced.add(choice, BorderLayout.CENTER);
        return spaced;
    }

    private void styled(JTextComponent field) {
        field.setFont(DesktopPalette.BODY_FONT);
        field.setBackground(DesktopPalette.QUIET_HOVER);
        field.setForeground(DesktopPalette.TEXT);
        field.setCaretColor(DesktopPalette.TEXT);
        field.setSelectionColor(DesktopPalette.ACCENT);
        field.setSelectedTextColor(DesktopPalette.TEXT);
        field.setBorder(fieldBorder(false));
        field.addFocusListener(new FocusOutline(field));
    }

    private Border fieldBorder(boolean focused) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(focused ? DesktopPalette.ACCENT_HOVER : DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(6, 8, 6, 8));
    }

    private class FocusOutline implements FocusListener {

        private final JTextComponent field;

        private FocusOutline(JTextComponent field) {
            this.field = field;
        }

        @Override
        public void focusGained(FocusEvent event) {
            field.setBorder(fieldBorder(true));
        }

        @Override
        public void focusLost(FocusEvent event) {
            field.setBorder(fieldBorder(false));
        }
    }
}
