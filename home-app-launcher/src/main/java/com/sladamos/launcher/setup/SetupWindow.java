package com.sladamos.launcher.setup;

import com.sladamos.launcher.DesktopButton;
import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import com.sladamos.launcher.HamsterImage;
import com.sladamos.launcher.module.choice.ModuleChoicePage;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

public class SetupWindow {

    private static final int CORNER = 18;
    private static final int LOGO_SIZE = 32;
    private static final int WIDTH = 540;
    private static final String COMPUTER_GLYPH = "";
    private static final String CLOUD_GLYPH = "";
    private static final String FILE_GLYPH = "";
    private static final String EDIT_GLYPH = "";

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final HamsterImage hamsterImage = new HamsterImage();
    private final SetupLook setupLook = new SetupLook();
    private final ChosenConfigReader chosenConfigReader = new ChosenConfigReader();
    private final QuestionWindow questionWindow = new QuestionWindow(texts, "setup.leave");
    private final QuestionWindow moduleQuestion = new QuestionWindow(texts, "modules.leave");
    private final CloudForm cloudForm = new CloudForm(setupLook, texts);
    private final JDialog dialog = new JDialog((Dialog) null, true);
    private final JPanel pageHolder = setupLook.transparent(new BorderLayout());
    private final JLabel filesStatus = new JLabel();
    private final JLabel formStatus = new JLabel();
    private final JLabel chosenFileNames = new JLabel();
    private final AtomicBoolean checking = new AtomicBoolean();
    private final ConfigFiles configFiles;
    private final CloudCheck cloudCheck;
    private final Optional<ModuleChoicePage> moduleChoicePage;
    private final JPanel wherePage;
    private final JPanel cloudWayPage;
    private final JPanel filesPage;
    private final JPanel formPage;
    private List<Path> chosenFiles = List.of();
    private boolean choosingModules;
    private SetupResult setupResult = SetupResult.CANCELLED;

    public SetupWindow(SetupParts setupParts) {
        this.configFiles = setupParts.configFiles();
        this.cloudCheck = setupParts.cloudCheck();
        this.moduleChoicePage = setupParts.moduleChoiceService().map(ModuleChoicePage::new);
        this.wherePage = wherePage();
        this.cloudWayPage = cloudWayPage();
        this.filesPage = filesPage();
        this.formPage = formPage();
        cloudForm.onEnter(event -> saveForm());
        JLabel logo = new JLabel(new ImageIcon(hamsterImage.scaledTo(LOGO_SIZE)));
        JLabel name = desktopButtons.label(texts.getString("setup.welcome"), DesktopPalette.ITEM_FONT);
        name.setForeground(DesktopPalette.MUTED);
        name.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        JPanel header = setupLook.transparent(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        header.add(logo, BorderLayout.WEST);
        header.add(name, BorderLayout.CENTER);
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(20, 24, 18, 24)));
        content.add(header, BorderLayout.NORTH);
        content.add(pageHolder, BorderLayout.CENTER);
        dialog.setUndecorated(true);
        dialog.setTitle(texts.getString("setup.title"));
        dialog.setIconImage(hamsterImage.full());
        dialog.setContentPane(content);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.addWindowListener(new CloseAsks());
        dialog.getRootPane()
                .registerKeyboardAction(
                        event -> askToClose(),
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public SetupResult showAndWait() {
        showPage(wherePage);
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
        return setupResult;
    }

    private JPanel wherePage() {
        List<SetupChoice> choices = List.of(
                new SetupChoice(
                        COMPUTER_GLYPH,
                        texts.getString("setup.where.local"),
                        texts.getString("setup.where.local.text"),
                        this::chooseLocal),
                new SetupChoice(
                        CLOUD_GLYPH,
                        texts.getString("setup.where.cloud"),
                        texts.getString("setup.where.cloud.text"),
                        () -> showPage(cloudWayPage)));
        JLabel hint = new JLabel(texts.getString("setup.where.hint"));
        hint.setForeground(DesktopPalette.MUTED);
        List<JComponent> buttons = List.of(quietButton("setup.close", this::askToClose));
        return setupLook.panelOf(new SetupPage(
                texts.getString("setup.where.title"),
                texts.getString("setup.where.subtitle"),
                setupLook.choices(choices),
                setupLook.footer(hint, buttons)));
    }

    private JPanel cloudWayPage() {
        List<SetupChoice> choices = List.of(
                new SetupChoice(
                        FILE_GLYPH,
                        texts.getString("setup.cloud.files"),
                        texts.getString("setup.cloud.files.text"),
                        this::chooseFiles),
                new SetupChoice(
                        EDIT_GLYPH,
                        texts.getString("setup.cloud.form"),
                        texts.getString("setup.cloud.form.text"),
                        () -> showPage(formPage)));
        JLabel hint = new JLabel(texts.getString("setup.cloud.hint"));
        hint.setForeground(DesktopPalette.MUTED);
        List<JComponent> buttons = List.of(quietButton("setup.back", () -> showPage(wherePage)));
        return setupLook.panelOf(new SetupPage(
                texts.getString("setup.cloud.title"),
                texts.getString("setup.cloud.subtitle"),
                setupLook.choices(choices),
                setupLook.footer(hint, buttons)));
    }

    private JPanel filesPage() {
        chosenFileNames.setFont(DesktopPalette.BODY_FONT);
        chosenFileNames.setForeground(DesktopPalette.TEXT);
        List<JComponent> buttons = List.of(
                quietButton("setup.back", () -> showPage(cloudWayPage)),
                quietButton("setup.files.other", this::chooseFiles),
                accentButton("setup.save", this::saveFiles));
        return setupLook.panelOf(new SetupPage(
                texts.getString("setup.files.title"),
                texts.getString("setup.files.subtitle"),
                chosenFileNames,
                setupLook.footer(filesStatus, buttons)));
    }

    private JPanel formPage() {
        formStatus.setText(desktopButtons.wrapped(texts.getString("setup.status.formHint")));
        formStatus.setForeground(DesktopPalette.MUTED);
        List<JComponent> buttons = List.of(
                quietButton("setup.back", () -> showPage(cloudWayPage)),
                accentButton("setup.save", this::saveForm));
        return setupLook.panelOf(new SetupPage(
                texts.getString("setup.form.title"),
                texts.getString("setup.form.subtitle"),
                cloudForm.panel(),
                setupLook.footer(formStatus, buttons)));
    }

    private void chooseLocal() {
        configFiles.writeLocal();
        finish();
    }

    private void chooseFiles() {
        FileDialog fileDialog = new FileDialog(dialog, texts.getString("setup.files.choose"), FileDialog.LOAD);
        fileDialog.setMultipleMode(true);
        fileDialog.setFile("*.properties");
        fileDialog.setVisible(true);
        List<Path> files =
                Arrays.stream(fileDialog.getFiles()).map(File::toPath).toList();
        if (files.isEmpty()) {
            return;
        }
        chosenFiles = files;
        String names = files.stream().map(file -> "• " + file.getFileName()).collect(Collectors.joining("\n"));
        chosenFileNames.setText(desktopButtons.wrapped(names));
        showStatus(filesStatus, new StatusMessage(texts.getString("setup.status.ready"), DesktopPalette.MUTED));
        showPage(filesPage);
    }

    private void saveFiles() {
        try {
            ChosenConfig chosenConfig = chosenConfigReader.read(chosenFiles);
            PendingSave pendingSave = new PendingSave(chosenConfig.cloudSettings(), filesStatus);
            checkThenSave(pendingSave, () -> configFiles.copyChosen(chosenConfig));
        } catch (SetupProblemException problem) {
            showOutcome(filesStatus, problem.checkOutcome());
        } catch (UncheckedIOException exception) {
            showOutcome(filesStatus, CheckOutcome.NOT_CONFIG_FILES);
        }
    }

    private void saveForm() {
        cloudForm
                .cloudSettings()
                .ifPresentOrElse(
                        cloudSettings -> checkThenSave(
                                new PendingSave(cloudSettings, formStatus),
                                () -> configFiles.writeCloud(cloudSettings)),
                        () -> showOutcome(formStatus, CheckOutcome.WRONG_CONNECTION_STRING));
    }

    private void checkThenSave(PendingSave pendingSave, Runnable save) {
        if (!checking.compareAndSet(false, true)) {
            return;
        }
        String checkingText = texts.getString("setup.status.checking");
        showStatus(pendingSave.status(), new StatusMessage(checkingText, DesktopPalette.MUTED));
        Thread.ofVirtual().name("cloud-check").start(() -> {
            CheckOutcome outcome = cloudCheck.check(pendingSave.cloudSettings());
            SwingUtilities.invokeLater(() -> {
                checking.set(false);
                if (!outcome.connected()) {
                    showOutcome(pendingSave.status(), outcome);
                    return;
                }
                try {
                    save.run();
                    finish();
                } catch (UncheckedIOException exception) {
                    showOutcome(pendingSave.status(), CheckOutcome.OTHER_PROBLEM);
                }
            });
        });
    }

    private void showOutcome(JLabel status, CheckOutcome outcome) {
        String text = texts.getString("setup.check." + outcome.name());
        showStatus(status, new StatusMessage(text, DesktopPalette.DANGER));
    }

    private void showStatus(JLabel status, StatusMessage statusMessage) {
        status.setText(desktopButtons.wrapped(statusMessage.text()));
        status.setForeground(statusMessage.color());
        resize();
    }

    private void finish() {
        moduleChoicePage.ifPresentOrElse(this::chooseModules, this::finishSetup);
    }

    private void chooseModules(ModuleChoicePage page) {
        choosingModules = true;
        List<JComponent> buttons =
                List.of(accentButton("setup.save", () -> page.save(this::finishSetup, this::resize)));
        showPage(setupLook.panelOf(new SetupPage(
                texts.getString("setup.modules.title"),
                texts.getString("setup.modules.subtitle"),
                page.body(),
                setupLook.footer(page.status(), buttons))));
        page.load(this::resize);
    }

    private void finishSetup() {
        setupResult = SetupResult.SAVED;
        dialog.dispose();
    }

    private void askToClose() {
        if (choosingModules) {
            if (moduleQuestion.asksToLeave(dialog)) {
                dialog.dispose();
            }
            return;
        }
        boolean typed = cloudForm.hasInput() || !chosenFiles.isEmpty();
        if (!typed || questionWindow.asksToLeave(dialog)) {
            dialog.dispose();
        }
    }

    private void showPage(JPanel page) {
        pageHolder.removeAll();
        pageHolder.add(page, BorderLayout.CENTER);
        resize();
        pageHolder.repaint();
    }

    private void resize() {
        Point topLeft = dialog.isVisible() ? dialog.getLocation() : null;
        dialog.pack();
        Dimension packed = dialog.getSize();
        Dimension size = new Dimension(Math.max(WIDTH, packed.width), packed.height);
        dialog.setSize(size);
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        if (topLeft != null) {
            dialog.setLocation(topLeft);
        }
    }

    private JComponent quietButton(String textKey, Runnable onClick) {
        DesktopButton desktopButton = new DesktopButton(texts.getString(textKey), onClick);
        return desktopButtons.button(desktopButton, DesktopButtons.QUIET);
    }

    private JComponent accentButton(String textKey, Runnable onClick) {
        DesktopButton desktopButton = new DesktopButton(texts.getString(textKey), onClick);
        return desktopButtons.button(desktopButton, DesktopButtons.ACCENT);
    }

    private record PendingSave(CloudSettings cloudSettings, JLabel status) {}

    private record StatusMessage(String text, Color color) {}

    private class CloseAsks implements WindowListener {

        @Override
        public void windowClosing(WindowEvent event) {
            askToClose();
        }

        @Override
        public void windowOpened(WindowEvent event) {}

        @Override
        public void windowClosed(WindowEvent event) {}

        @Override
        public void windowIconified(WindowEvent event) {}

        @Override
        public void windowDeiconified(WindowEvent event) {}

        @Override
        public void windowActivated(WindowEvent event) {}

        @Override
        public void windowDeactivated(WindowEvent event) {}
    }
}
