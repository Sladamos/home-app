package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import com.sladamos.launcher.update.module.ModuleRelease;
import com.sladamos.launcher.update.module.ModuleStep;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HomeAppUpdates implements Updates {

    private static final Logger log = LoggerFactory.getLogger(HomeAppUpdates.class);
    private static final String CORE = UpdatePriority.CORE;
    private static final String CORE_NAME = "HomeApp";
    private static final boolean SKIP_PUT_OFF = true;
    private static final boolean SHOW_EVERYTHING = false;

    private final UpdateParts updateParts;
    private final UpdateMemory updateMemory;
    private final UpdatePriority updatePriority;
    private final Locale locale;
    private final ReleaseNotesReader releaseNotesReader = new ReleaseNotesReader();
    private final FreshUpdateNames freshUpdateNames = new FreshUpdateNames();
    private final CombinedUpdates combinedUpdates;

    public HomeAppUpdates(UpdateParts updateParts, UpdateMemory updateMemory) {
        this.updateParts = updateParts;
        this.updateMemory = updateMemory;
        this.updatePriority = new UpdatePriority(updateMemory.dismissedUpdates(), updateMemory.releaseWave());
        this.locale = updateMemory.notesSettings().locale();
        this.combinedUpdates = new CombinedUpdates(updateParts);
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void confirmStart() {
        updateParts.moduleRollback().confirmStart();
    }

    @Override
    public InstallationOutcome lastInstallation() {
        return updateParts.coreUpdates().lastInstallation();
    }

    @Override
    public List<FreshUpdate> freshUpdates() {
        List<FreshUpdate> freshUpdates = new ArrayList<>();
        AppVersion coreVersion = updateParts.coreUpdates().installedVersion();
        ModuleVersions moduleVersions = updateParts.moduleVersions();
        log.info(
                "HomeApp {} runs with the modules {}, installed {}",
                coreVersion.text(),
                namesOf(moduleVersions.loaded()),
                namesOf(moduleVersions.available()));
        UpdateNotesSettings notesSettings = updateMemory.notesSettings();
        ReleaseNotes coreNotes = releaseNotesReader.readFile(notesSettings.coreNotesFile());
        FreshUpdate coreCandidate = new FreshUpdate(CORE_NAME, coreVersion, coreNotes.in(locale));
        freshUpdate(new FreshCandidate(CORE, coreCandidate, notesSettings.installationHistory()))
                .ifPresent(freshUpdates::add);
        for (ModulePackage loaded : updateParts.moduleVersions().loaded()) {
            ReleaseNotes moduleNotes = releaseNotesReader.readFile(loaded.notesFile());
            FreshUpdate candidate =
                    new FreshUpdate(loaded.names().in(locale), loaded.version(), moduleNotes.in(locale));
            freshUpdate(new FreshCandidate(loaded.id(), candidate, InstallationHistory.NEW))
                    .ifPresent(freshUpdates::add);
        }
        return freshUpdates;
    }

    @Override
    public void offerWhenNewer(RunningApplication runningApplication) {
        Thread.ofVirtual().name("update-check").start(() -> {
            try {
                updateParts.coreUpdates().keepOnlyTheRunningInstaller();
                Optional<Runnable> offer = nextOffer(runningApplication, SKIP_PUT_OFF);
                offer.ifPresent(SwingUtilities::invokeLater);
            } catch (UpdateFailedException exception) {
                log.info("Could not check for a newer HomeApp: {}", exception.getMessage());
            }
        });
    }

    @Override
    public void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice) {
        Thread.ofVirtual().name("update-check").start(() -> {
            try {
                Optional<Runnable> offer = nextOffer(runningApplication, SHOW_EVERYTHING);
                AppVersion installedVersion = updateParts.coreUpdates().installedVersion();
                SwingUtilities.invokeLater(
                        () -> offer.ifPresentOrElse(Runnable::run, () -> updateNotice.upToDate(installedVersion)));
            } catch (UpdateFailedException exception) {
                log.warn("Could not check for a newer HomeApp: {}", exception.getMessage());
                SwingUtilities.invokeLater(updateNotice::checkFailed);
            }
        });
    }

    @Override
    public Optional<UpdateRollback> rollback() {
        Optional<ModuleStep> moduleStep = updateParts.moduleRollback().stepBack();
        if (moduleStep.isPresent()) {
            ModulePackage previous = moduleStep.get().previous();
            return Optional.of(new UpdateRollback(previous.names().in(locale), previous.version()));
        }
        Optional<AppVersion> coreVersion = updateParts.coreUpdates().rollbackVersion();
        return coreVersion.map(version -> new UpdateRollback(CORE_NAME, version));
    }

    @Override
    public void rollBack() {
        Optional<ModuleStep> moduleStep = updateParts.moduleRollback().stepBack();
        if (moduleStep.isEmpty()) {
            updateParts.coreUpdates().rollBack();
            return;
        }
        ModulePackage rejected = moduleStep.get().rejected();
        updateParts.moduleRollback().rejectAndStepBack(moduleStep.get());
        updateMemory.dismissedUpdates().dismiss(rejected.id(), rejected.version());
        updateParts.applicationRestart().startAgainAfterThisProgramEnds();
    }

    @Override
    public Optional<ModulePackage> stepBackFrom(ModulePackage brokenModule) {
        Optional<ModuleStep> moduleStep = updateParts.moduleRollback().stepBackFrom(brokenModule);
        if (moduleStep.isEmpty()) {
            return Optional.empty();
        }
        updateMemory.dismissedUpdates().dismiss(brokenModule.id(), brokenModule.version());
        try {
            updateParts.moduleRollback().rejectAndStepBack(moduleStep.get());
        } catch (UpdateFailedException exception) {
            log.warn(
                    "Could not set {} {} aside",
                    brokenModule.id(),
                    brokenModule.version().text(),
                    exception);
        }
        return Optional.of(moduleStep.get().previous());
    }

    private List<String> namesOf(List<ModulePackage> modulePackages) {
        return modulePackages.stream()
                .map(modulePackage ->
                        modulePackage.id() + " " + modulePackage.version().text())
                .toList();
    }

    private Optional<FreshUpdate> freshUpdate(FreshCandidate freshCandidate) {
        SeenVersions seenVersions = updateMemory.seenVersions();
        FreshUpdate update = freshCandidate.update();
        SeenCandidate seenCandidate =
                new SeenCandidate(freshCandidate.subject(), update.version(), freshCandidate.history());
        boolean fresh = seenVersions.isNewSince(seenCandidate);
        seenVersions.see(freshCandidate.subject(), update.version());
        return fresh ? Optional.of(update) : Optional.empty();
    }

    private record FreshCandidate(String subject, FreshUpdate update, InstallationHistory history) {}

    private Optional<Runnable> nextOffer(RunningApplication runningApplication, boolean skipPutOff) {
        Optional<PublishedRelease> coreRelease = updateParts.coreUpdates().newerRelease();
        List<AvailableModuleUpdate> moduleUpdates = updateParts.moduleUpdates().newerReleases();
        UpdateCandidates candidates = new UpdateCandidates(coreRelease, moduleUpdates);
        ChosenUpdate chosen = updatePriority.choose(candidates, skipPutOff);
        if (chosen.isEmpty()) {
            return Optional.empty();
        }
        UpdateBundle updateBundle = bundleOf(chosen);
        log.info(
                "Offering the update {}",
                freshUpdateNames.namesOf(updateBundle.view().parts()));
        return Optional.of(() -> combinedUpdates.offer(updateBundle, runningApplication));
    }

    private UpdateBundle bundleOf(ChosenUpdate chosen) {
        List<FreshUpdate> parts = new ArrayList<>();
        chosen.coreRelease().map(this::corePart).ifPresent(parts::add);
        chosen.moduleUpdates().stream().map(this::modulePart).forEach(parts::add);
        boolean withCore = chosen.coreRelease().isPresent();
        BundleOfferView view = new BundleOfferView(parts, chosen.totalBytes(), withCore);
        return new UpdateBundle(chosen, view, () -> putOff(chosen));
    }

    private FreshUpdate corePart(PublishedRelease release) {
        ReleaseNotes notes = updateMemory.releaseNotesSource().notesAt(release.notes());
        return new FreshUpdate(CORE_NAME, release.version(), notes.in(locale));
    }

    private FreshUpdate modulePart(AvailableModuleUpdate update) {
        ModuleRelease release = update.release();
        ReleaseNotes notes = updateMemory.releaseNotesSource().notesAt(release.notes());
        String name = update.installed().names().in(locale);
        return new FreshUpdate(name, release.version(), notes.in(locale));
    }

    private void putOff(ChosenUpdate chosen) {
        log.info("The update was put off with Later");
        DismissedUpdates dismissedUpdates = updateMemory.dismissedUpdates();
        chosen.coreRelease().ifPresent(release -> dismissedUpdates.dismiss(CORE, release.version()));
        for (AvailableModuleUpdate update : chosen.moduleUpdates()) {
            ModuleRelease release = update.release();
            dismissedUpdates.dismiss(release.moduleId(), release.version());
        }
    }
}
