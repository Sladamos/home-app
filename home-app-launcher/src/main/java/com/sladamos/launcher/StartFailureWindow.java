package com.sladamos.launcher;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class StartFailureWindow {

    private static final String ERROR_GLYPH = "";
    private static final int CORNER = 18;
    private static final float GLYPH_SIZE = 26f;

    private final JDialog dialog = new JDialog((Dialog) null, true);
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final HamsterImage hamsterImage = new HamsterImage();
    private FailureAnswer chosenAnswer = FailureAnswer.CLOSE;

    public StartFailureWindow(StartFailureView view) {
        StartFailureTexts texts = view.texts();
        JLabel glyph = new JLabel(ERROR_GLYPH);
        glyph.setFont(new WindowsGlyphs().font(GLYPH_SIZE));
        glyph.setForeground(DesktopPalette.DANGER);
        glyph.setVerticalAlignment(SwingConstants.TOP);
        glyph.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 16));
        JLabel title = label(texts.title(), DesktopPalette.TITLE_FONT);
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        JLabel body = label(desktopButtons.wrapped(texts.body()), DesktopPalette.BODY_FONT);
        body.setForeground(DesktopPalette.MUTED);
        JPanel message = new JPanel(new BorderLayout());
        message.setOpaque(false);
        message.add(title, BorderLayout.NORTH);
        if (texts.hasBody()) {
            message.add(body, BorderLayout.CENTER);
        }
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        view.helps().forEach(help -> {
            DesktopButton helpButton = new DesktopButton(help.label(), help.onClick());
            buttons.add(desktopButtons.button(helpButton, DesktopButtons.QUIET));
        });
        List<AnswerButton> answers = view.answers();
        AnswerButton mainAnswer = answers.getLast();
        answers.forEach(answer -> {
            HighlightColors colors = answer.equals(mainAnswer) ? DesktopButtons.ACCENT : DesktopButtons.QUIET;
            DesktopButton answerButton = new DesktopButton(answer.label(), () -> choose(answer.answer()));
            buttons.add(desktopButtons.button(answerButton, colors));
        });
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(22, 22, 18, 22)));
        content.add(glyph, BorderLayout.WEST);
        content.add(message, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setIconImage(hamsterImage.full());
        dialog.setUndecorated(true);
        dialog.setTitle(texts.title());
        dialog.setContentPane(content);
    }

    public FailureAnswer showAndWait() {
        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        dialog.setLocationRelativeTo(null);
        dialog.setAlwaysOnTop(true);
        dialog.setVisible(true);
        return chosenAnswer;
    }

    private void choose(FailureAnswer answer) {
        chosenAnswer = answer;
        dialog.dispose();
    }

    private JLabel label(String text, Font font) {
        return desktopButtons.label(text, font);
    }
}
