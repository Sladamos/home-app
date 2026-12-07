package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import com.sladamos.launcher.update.UpdateFailedException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.text.MessageFormat;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleChoicePage {

    private static final Logger log = LoggerFactory.getLogger(ModuleChoicePage.class);

    private final ModuleChoiceService moduleChoiceService;
    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final ModuleRows moduleRows = new ModuleRows(texts);
    private final JPanel body = new JPanel(new BorderLayout());
    private final JLabel status = new JLabel();
    private final AtomicBoolean working = new AtomicBoolean();
    private Optional<ModuleSelection> moduleSelection = Optional.empty();

    public ModuleChoicePage(ModuleChoiceService moduleChoiceService) {
        this.moduleChoiceService = moduleChoiceService;
        body.setOpaque(false);
    }

    public JComponent body() {
        return body;
    }

    public JLabel status() {
        return status;
    }

    public boolean hasChanges() {
        return moduleSelection.map(ModuleSelection::hasChanges).orElse(false);
    }

    public void load(Runnable onLayout) {
        showStatus(texts.getString("modules.loading"), DesktopPalette.MUTED);
        Thread.ofVirtual().name("module-options").start(() -> {
            ModuleOptions moduleOptions = moduleChoiceService.options();
            SwingUtilities.invokeLater(() -> {
                ModuleSelection loaded = new ModuleSelection(moduleOptions.options());
                moduleSelection = Optional.of(loaded);
                body.removeAll();
                body.add(moduleRows.rowsFor(loaded, () -> showStatus("", DesktopPalette.MUTED)), BorderLayout.CENTER);
                String note = moduleOptions.publishedKnown() ? "" : texts.getString("modules.publishedUnknown");
                showStatus(note, DesktopPalette.MUTED);
                onLayout.run();
            });
        });
    }

    public void save(Runnable onSaved, Runnable onLayout) {
        if (moduleSelection.isEmpty() || !working.compareAndSet(false, true)) {
            return;
        }
        ModuleSelection chosen = moduleSelection.get();
        if (!chosen.canBeSaved()) {
            working.set(false);
            showStatus(texts.getString("modules.noneChosen"), DesktopPalette.DANGER);
            onLayout.run();
            return;
        }
        List<ModuleOption> checkedOptions = chosen.checkedOptions();
        Thread.ofVirtual().name("module-choice").start(() -> {
            try {
                moduleChoiceService.choose(checkedOptions, this::showProgress);
                SwingUtilities.invokeLater(() -> {
                    working.set(false);
                    onSaved.run();
                });
            } catch (UpdateFailedException | UnavailableModuleException | NoModuleChosenException exception) {
                log.warn("Could not save the module choice: {}", exception.getMessage());
                SwingUtilities.invokeLater(() -> {
                    working.set(false);
                    showStatus(texts.getString("modules.failed"), DesktopPalette.DANGER);
                    onLayout.run();
                });
            }
        });
    }

    private void showProgress(int percent) {
        String text = MessageFormat.format(texts.getString("modules.downloading"), percent);
        SwingUtilities.invokeLater(() -> showStatus(text, DesktopPalette.MUTED));
    }

    private void showStatus(String text, Color color) {
        status.setText(text.isEmpty() ? "" : desktopButtons.wrapped(text));
        status.setForeground(color);
    }
}
