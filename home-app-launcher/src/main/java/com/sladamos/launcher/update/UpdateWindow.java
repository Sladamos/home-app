package com.sladamos.launcher.update;

import com.sladamos.launcher.DesktopButton;
import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import com.sladamos.launcher.HamsterImage;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.geom.RoundRectangle2D;
import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class UpdateWindow {

    private static final int CORNER = 18;
    private static final int LOGO_SIZE = 40;
    private static final int SHOWN_NOTES = 6;

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final ReleaseNotesList releaseNotesList = new ReleaseNotesList(SHOWN_NOTES);
    private final HamsterImage hamsterImage = new HamsterImage();
    private final JDialog dialog = new JDialog((Dialog) null, false);
    private final JLabel title = desktopButtons.label("", DesktopPalette.TITLE_FONT);
    private final JLabel body = desktopButtons.label("", DesktopPalette.BODY_FONT);
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final BundleNotes bundleNotes = new BundleNotes();
    private final FreshUpdateNames freshUpdateNames = new FreshUpdateNames();
    private int shownPercent = -1;
    private boolean withCore;

    public UpdateWindow() {
        JLabel logo = new JLabel(new ImageIcon(hamsterImage.scaledTo(LOGO_SIZE)));
        logo.setVerticalAlignment(SwingConstants.TOP);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        body.setForeground(DesktopPalette.MUTED);
        JPanel message = new JPanel(new BorderLayout());
        message.setOpaque(false);
        message.add(title, BorderLayout.NORTH);
        message.add(body, BorderLayout.CENTER);
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(22, 22, 18, 22)));
        content.add(logo, BorderLayout.WEST);
        content.add(message, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setIconImage(hamsterImage.full());
        dialog.setUndecorated(true);
        dialog.setContentPane(content);
    }

    public void offerBundle(BundleOfferView view, UpdateChoices choices) {
        withCore = view.withCore();
        List<FreshUpdate> parts = view.parts();
        List<String> notes = bundleNotes.notesOf(parts);
        String textKey = withCore ? "update.bundle.text" : "update.module.text";
        String text = MessageFormat.format(texts.getString(textKey), view.megabytes());
        show(titleOf(parts), withNotes(notes, text));
        if (withCore && (notes.isEmpty() || releaseNotesList.hiddenOf(notes) > 0)) {
            buttons.add(quietButton("update.whatsNew", choices::showReleasePage));
        }
        buttons.add(quietButton("update.later", () -> {
            choices.later();
            dialog.dispose();
        }));
        buttons.add(accentButton("update.install", choices::install));
        showResized();
    }

    public void bundleReady(Runnable installNow) {
        body.setText(desktopButtons.wrapped(texts.getString("update.bundle.ready")));
        buttons.removeAll();
        buttons.add(quietButton("update.later", dialog::dispose));
        String buttonKey = withCore ? "update.installNow" : "update.restartNow";
        buttons.add(accentButton(buttonKey, installNow));
        showResized();
    }

    private String titleOf(List<FreshUpdate> parts) {
        if (parts.size() == 1) {
            FreshUpdate part = parts.getFirst();
            return MessageFormat.format(
                    texts.getString("update.module.title"),
                    part.name(),
                    part.version().text());
        }
        return MessageFormat.format(texts.getString("update.bundle.title"), freshUpdateNames.namesOf(parts));
    }

    private void show(String titleText, String bodyHtml) {
        dialog.setTitle(titleText);
        title.setText(titleText);
        body.setText(bodyHtml);
        buttons.removeAll();
    }

    private String withNotes(List<String> notes, String text) {
        if (notes.isEmpty()) {
            return desktopButtons.wrapped(text);
        }
        int hidden = releaseNotesList.hiddenOf(notes);
        String more = hidden > 0 ? MessageFormat.format(texts.getString("update.moreNotes"), hidden) + "\n\n" : "";
        String plain = desktopButtons.escaped(more + text);
        return desktopButtons.wrappedHtml(
                releaseNotesList.htmlOf(notes) + "<div style='margin-top:8px'>" + plain + "</div>");
    }

    public void startDownload(Runnable cancel) {
        shownPercent = 0;
        body.setText(desktopButtons.wrapped(MessageFormat.format(texts.getString("update.downloading"), 0)));
        buttons.removeAll();
        buttons.add(quietButton("update.cancel", () -> {
            cancel.run();
            dialog.dispose();
        }));
        showResized();
    }

    public void downloading(int percent) {
        if (percent == shownPercent) {
            return;
        }
        shownPercent = percent;
        body.setText(desktopButtons.wrapped(MessageFormat.format(texts.getString("update.downloading"), percent)));
    }

    public void installing() {
        String textKey = withCore ? "update.installing" : "update.restarting";
        body.setText(desktopButtons.wrapped(texts.getString(textKey)));
        buttons.removeAll();
        showResized();
    }

    public void failed() {
        body.setText(desktopButtons.wrapped(texts.getString("update.failed")));
        buttons.removeAll();
        buttons.add(accentButton("update.close", dialog::dispose));
        showResized();
    }

    private void showResized() {
        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        if (!dialog.isVisible()) {
            dialog.setLocationRelativeTo(null);
            dialog.setVisible(true);
        }
        dialog.toFront();
    }

    private JComponent quietButton(String textKey, Runnable onClick) {
        DesktopButton desktopButton = new DesktopButton(texts.getString(textKey), onClick);
        return desktopButtons.button(desktopButton, DesktopButtons.QUIET);
    }

    private JComponent accentButton(String textKey, Runnable onClick) {
        DesktopButton desktopButton = new DesktopButton(texts.getString(textKey), onClick);
        return desktopButtons.button(desktopButton, DesktopButtons.ACCENT);
    }
}
