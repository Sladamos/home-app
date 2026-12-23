package com.sladamos.launcher.setup;

import com.sladamos.launcher.DesktopButton;
import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class QuestionWindow {

    private static final int CORNER = 18;

    private final ResourceBundle texts;
    private final String textPrefix;
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private boolean leaving;

    public QuestionWindow(ResourceBundle texts, String textPrefix) {
        this.texts = texts;
        this.textPrefix = textPrefix;
    }

    public boolean asksToLeave(Window owner) {
        JDialog dialog = new JDialog(owner, JDialog.DEFAULT_MODALITY_TYPE);
        leaving = false;
        JLabel title = desktopButtons.label(texts.getString(textPrefix + ".title"), DesktopPalette.TITLE_FONT);
        JLabel body = desktopButtons.label(texts.getString(textPrefix + ".text"), DesktopPalette.BODY_FONT);
        body.setForeground(DesktopPalette.MUTED);
        body.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        DesktopButton stay = new DesktopButton(texts.getString(textPrefix + ".stay"), dialog::dispose);
        DesktopButton discard = new DesktopButton(texts.getString(textPrefix + ".discard"), () -> {
            leaving = true;
            dialog.dispose();
        });
        buttons.add(desktopButtons.button(stay, DesktopButtons.QUIET));
        buttons.add(desktopButtons.button(discard, DesktopButtons.ACCENT));
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(20, 22, 16, 22)));
        content.add(title, BorderLayout.NORTH);
        content.add(body, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setUndecorated(true);
        dialog.setContentPane(content);
        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return leaving;
    }
}
