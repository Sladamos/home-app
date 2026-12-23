package com.sladamos.launcher;

import com.sladamos.core.DesktopNotice;
import com.sladamos.core.DesktopNoticeSink;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.module.choice.LauncherModuleManager;
import com.sladamos.launcher.module.choice.ModuleChoiceService;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ApplicationRestart;
import com.sladamos.launcher.update.FreshUpdate;
import com.sladamos.launcher.update.FreshUpdateNames;
import com.sladamos.launcher.update.InstallationOutcome;
import com.sladamos.launcher.update.ModuleChoiceAssembly;
import com.sladamos.launcher.update.UpdateFailedException;
import com.sladamos.launcher.update.UpdateNotice;
import com.sladamos.launcher.update.UpdateRollback;
import com.sladamos.launcher.update.Updates;
import java.awt.AWTException;
import java.awt.Desktop;
import java.awt.Image;
import java.awt.Point;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TrayDesktopShell implements DesktopShell {

    private static final Logger log = LoggerFactory.getLogger(TrayDesktopShell.class);
    private static final int SPLASH_STATUS_COUNT = 5;
    private static final String OPEN_GLYPH = "";
    private static final String UPDATE_GLYPH = "";
    private static final String SETTINGS_GLYPH = "";
    private static final String SETTINGS_PAGE = "settings";
    private static final String CLOSE_GLYPH = "";

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final LauncherLinks launcherLinks = new LauncherLinks();
    private final StartupSplash startupSplash = new StartupSplash();
    private final HomeAppFolder homeAppFolder;
    private final Updates updates;
    private final FreshUpdateNames freshUpdateNames = new FreshUpdateNames();
    private final ModuleChoiceAssembly moduleChoiceAssembly;
    private final ModuleTroubles moduleTroubles;

    public TrayDesktopShell(TrayParts trayParts) {
        this.homeAppFolder = trayParts.homeAppFolder();
        this.updates = trayParts.updates();
        this.moduleChoiceAssembly = trayParts.moduleChoiceAssembly();
        this.moduleTroubles = trayParts.moduleTroubles();
    }

    @Override
    public void starting() {
        List<String> statuses = startingStatuses();
        startupSplash.show(statuses);
    }

    @Override
    public void welcome(RunningApplication runningApplication) {
        updates.confirmStart();
        letChooseModules(runningApplication);
        showTray(runningApplication);
        open(runningApplication.address());
        updates.offerWhenNewer(runningApplication);
    }

    @Override
    public void open(URI address) {
        startupSplash.close();
        if (!Desktop.isDesktopSupported()) {
            log.warn("No desktop browser available; open {} yourself", address);
            return;
        }
        try {
            Desktop.getDesktop().browse(address);
        } catch (IOException exception) {
            log.warn("Could not open the browser at {}", address, exception);
        }
    }

    @Override
    public FailureAnswer startFailed(StartFailureReason reason) {
        startupSplash.close();
        StartFailureView view =
                switch (reason) {
                    case CLOUD_UNREACHABLE -> cloudUnreachableView();
                    case UNKNOWN -> unknownFailureView();
                };
        StartFailureWindow startFailureWindow = new StartFailureWindow(view);
        FailureAnswer answer = startFailureWindow.showAndWait();
        if (answer == FailureAnswer.ROLL_BACK) {
            rollBack();
        }
        return answer;
    }

    private void rollBack() {
        try {
            updates.rollBack();
        } catch (UpdateFailedException exception) {
            log.warn("Could not go back to the earlier HomeApp", exception);
        }
    }

    private List<AnswerButton> answersWith(AnswerButton close, List<AnswerButton> retries) {
        List<AnswerButton> answers = new ArrayList<>();
        answers.add(close);
        Optional<UpdateRollback> rollback = updates.rollback();
        rollback.ifPresent(previous -> answers.add(new AnswerButton(
                FailureAnswer.ROLL_BACK,
                MessageFormat.format(
                        texts.getString("start.failed.rollBack"),
                        previous.name(),
                        previous.version().text()))));
        answers.addAll(retries);
        return answers;
    }

    private StartFailureView cloudUnreachableView() {
        StartFailureTexts failureTexts = new StartFailureTexts(texts.getString("start.cloud.title"));
        List<FailureHelp> helps = List.of(
                new FailureHelp(
                        texts.getString("start.cloud.dashboard"), () -> open(launcherLinks.supabaseDashboard())),
                new FailureHelp(texts.getString("start.failed.logs"), this::showLogs));
        AnswerButton close = new AnswerButton(FailureAnswer.CLOSE, texts.getString("start.failed.close"));
        AnswerButton tryAgain = new AnswerButton(FailureAnswer.TRY_AGAIN, texts.getString("start.cloud.tryAgain"));
        List<AnswerButton> answers = answersWith(close, List.of(tryAgain));
        return new StartFailureView(failureTexts, helps, answers);
    }

    private StartFailureView unknownFailureView() {
        StartFailureTexts failureTexts =
                new StartFailureTexts(texts.getString("start.failed.title"), texts.getString("start.failed.text"));
        List<FailureHelp> helps = List.of(new FailureHelp(texts.getString("start.failed.logs"), this::showLogs));
        AnswerButton close = new AnswerButton(FailureAnswer.CLOSE, texts.getString("start.failed.close"));
        List<AnswerButton> answers = answersWith(close, List.of());
        return new StartFailureView(failureTexts, helps, answers);
    }

    private void showLogs() {
        Path logFolder = homeAppFolder.logFolder();
        try {
            Files.createDirectories(logFolder);
            Desktop.getDesktop().open(logFolder.toFile());
        } catch (IOException exception) {
            log.warn("Could not open the log folder {}", logFolder, exception);
        }
    }

    private List<String> startingStatuses() {
        return IntStream.rangeClosed(1, SPLASH_STATUS_COUNT)
                .mapToObj(number -> texts.getString("splash.status." + number))
                .toList();
    }

    private void showTray(RunningApplication runningApplication) {
        if (!SystemTray.isSupported()) {
            log.warn("No system tray available; HomeApp keeps running in the background");
            return;
        }
        SwingUtilities.invokeLater(() -> addTrayIcon(runningApplication));
    }

    private void addTrayIcon(RunningApplication runningApplication) {
        Image hamster = hamsterIcon();
        TrayIcon trayIcon = new TrayIcon(hamster, texts.getString("tray.tooltip"));
        trayIcon.setImageAutoSize(true);
        TrayMenu trayMenu = trayMenu(new TrayMenuParts(hamster, trayIcon), runningApplication);
        trayIcon.addMouseListener(new TrayIconClicks(trayMenu, runningApplication));
        try {
            SystemTray.getSystemTray().add(trayIcon);
            showHint(trayIcon);
            TrayNotices trayNotices = new TrayNotices(trayIcon, runningApplication);
            trayIcon.addActionListener(event -> trayNotices.openClicked());
            runningApplication.showNotices(trayNotices);
        } catch (AWTException exception) {
            log.warn("Could not add HomeApp to the system tray", exception);
        }
    }

    private void showHint(TrayIcon trayIcon) {
        List<ModuleTrouble> troubles = moduleTroubles.all();
        if (!troubles.isEmpty()) {
            troubles.forEach(trouble -> showTrouble(trayIcon, trouble));
            return;
        }
        InstallationOutcome lastInstallation = updates.lastInstallation();
        if (lastInstallation == InstallationOutcome.FAILED || lastInstallation == InstallationOutcome.CANCELLED) {
            String key = "update." + lastInstallation.name().toLowerCase(Locale.ROOT);
            trayIcon.displayMessage(
                    texts.getString(key + ".title"), texts.getString(key + ".text"), TrayIcon.MessageType.WARNING);
            return;
        }
        List<FreshUpdate> freshUpdates = updates.freshUpdates();
        if (freshUpdates.isEmpty()) {
            trayIcon.displayMessage(
                    texts.getString("tray.hint.title"), texts.getString("tray.hint.text"), TrayIcon.MessageType.INFO);
            return;
        }
        String updated = freshUpdateNames.namesOf(freshUpdates);
        String title = MessageFormat.format(texts.getString("update.fresh.title"), updated);
        log.info("Showing the notification after the update: {}", updated);
        trayIcon.displayMessage(title, texts.getString("tray.hint.text"), TrayIcon.MessageType.INFO);
    }

    private void showTrouble(TrayIcon trayIcon, ModuleTrouble trouble) {
        ModulePackage brokenModule = trouble.brokenModule();
        String name = brokenModule.names().in(Locale.getDefault());
        String brokenVersion = brokenModule.version().text();
        String title = trouble.previous()
                .map(previous -> MessageFormat.format(
                        texts.getString("module.stepBack.title"),
                        name,
                        previous.version().text()))
                .orElseGet(() -> MessageFormat.format(texts.getString("module.off.title"), name));
        String text = trouble.previous().isPresent()
                ? MessageFormat.format(texts.getString("module.stepBack.text"), brokenVersion)
                : texts.getString("module.off.text");
        trayIcon.displayMessage(title, text, TrayIcon.MessageType.WARNING);
    }

    private TrayMenu trayMenu(TrayMenuParts trayMenuParts, RunningApplication runningApplication) {
        TrayMenuHeader menuHeader = new TrayMenuHeader(
                trayMenuParts.hamster(), texts.getString("tray.tooltip"), texts.getString("tray.menu.subtitle"));
        TrayMenuItem openItem =
                new TrayMenuItem(OPEN_GLYPH, texts.getString("tray.open"), () -> open(runningApplication.address()));
        TrayMenuItem settingsItem = new TrayMenuItem(
                SETTINGS_GLYPH,
                texts.getString("tray.settings"),
                () -> open(runningApplication.address().resolve(SETTINGS_PAGE)));
        TrayMenuItem closeItem =
                new TrayMenuItem(CLOSE_GLYPH, texts.getString("tray.close"), runningApplication::close);
        if (!updates.available()) {
            return new TrayMenu(menuHeader, List.of(openItem, settingsItem, closeItem));
        }
        UpdateNotice updateNotice = new TrayUpdateNotice(trayMenuParts.trayIcon());
        TrayMenuItem updateItem = new TrayMenuItem(
                UPDATE_GLYPH,
                texts.getString("tray.updates"),
                () -> updates.checkOnRequest(runningApplication, updateNotice));
        return new TrayMenu(menuHeader, List.of(openItem, settingsItem, updateItem, closeItem));
    }

    private void letChooseModules(RunningApplication runningApplication) {
        if (moduleChoiceAssembly.service().isEmpty()) {
            return;
        }
        Supplier<ModuleChoiceService> currentModuleChoice =
                () -> moduleChoiceAssembly.service().orElseThrow();
        Runnable restartNow = () -> {
            ApplicationRestart applicationRestart = moduleChoiceAssembly.restart();
            applicationRestart.startAgainAfterThisProgramEnds();
            Thread.ofPlatform().name("restart").start(runningApplication::close);
        };
        LauncherModuleManager launcherModuleManager = new LauncherModuleManager(currentModuleChoice, restartNow);
        runningApplication.letChooseModules(launcherModuleManager);
    }

    private Image hamsterIcon() {
        URL iconLocation = getClass().getResource("/hamster.png");
        return Toolkit.getDefaultToolkit().getImage(iconLocation);
    }

    private record TrayMenuParts(Image hamster, TrayIcon trayIcon) {}

    private class TrayNotices implements DesktopNoticeSink {

        private final TrayIcon trayIcon;
        private final RunningApplication runningApplication;
        private final AtomicReference<String> clickablePath = new AtomicReference<>();

        private TrayNotices(TrayIcon trayIcon, RunningApplication runningApplication) {
            this.trayIcon = trayIcon;
            this.runningApplication = runningApplication;
        }

        @Override
        public void show(DesktopNotice notice) {
            clickablePath.set(notice.path());
            SwingUtilities.invokeLater(
                    () -> trayIcon.displayMessage(notice.title(), notice.text(), TrayIcon.MessageType.INFO));
        }

        private void openClicked() {
            Optional.ofNullable(clickablePath.getAndSet(null))
                    .map(path -> runningApplication.address().resolve(path))
                    .ifPresent(TrayDesktopShell.this::open);
        }
    }

    private class TrayUpdateNotice implements UpdateNotice {

        private final TrayIcon trayIcon;

        private TrayUpdateNotice(TrayIcon trayIcon) {
            this.trayIcon = trayIcon;
        }

        @Override
        public void upToDate(AppVersion installedVersion) {
            String text = MessageFormat.format(texts.getString("update.upToDate.text"), installedVersion.text());
            trayIcon.displayMessage(texts.getString("update.upToDate.title"), text, TrayIcon.MessageType.INFO);
        }

        @Override
        public void checkFailed() {
            trayIcon.displayMessage(
                    texts.getString("update.checkFailed.title"),
                    texts.getString("update.checkFailed.text"),
                    TrayIcon.MessageType.WARNING);
        }
    }

    private class TrayIconClicks implements MouseListener {

        private final TrayMenu trayMenu;
        private final RunningApplication runningApplication;

        private TrayIconClicks(TrayMenu trayMenu, RunningApplication runningApplication) {
            this.trayMenu = trayMenu;
            this.runningApplication = runningApplication;
        }

        @Override
        public void mouseClicked(MouseEvent event) {
            if (event.getButton() == MouseEvent.BUTTON1) {
                open(runningApplication.address());
            }
        }

        @Override
        public void mouseReleased(MouseEvent event) {
            if (event.getButton() == MouseEvent.BUTTON3) {
                Point cursor = new Point(event.getX(), event.getY());
                trayMenu.showAt(cursor);
            }
        }

        @Override
        public void mousePressed(MouseEvent event) {}

        @Override
        public void mouseEntered(MouseEvent event) {}

        @Override
        public void mouseExited(MouseEvent event) {}
    }
}
