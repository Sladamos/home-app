package com.sladamos.launcher.update;

import com.sladamos.launcher.update.github.GitHubModuleReleaseCatalog;
import com.sladamos.launcher.update.github.GitHubReleaseCatalog;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleReleaseCatalog;
import com.sladamos.launcher.update.module.ModuleRollback;
import com.sladamos.launcher.update.module.ModuleUpdateCheck;
import com.sladamos.launcher.update.module.ModuleUpdates;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

public class UpdatesAssembly {

    private static final String SYSTEM_ROOT = "SystemRoot";
    private static final String DEFAULT_SYSTEM_ROOT = "C:/Windows";
    private static final String PUT_OFF_FILE = "put-off.properties";
    private static final String SEEN_FILE = "seen.properties";

    private final AppVersionReader appVersionReader = new AppVersionReader();
    private final UpdateContexts updateContexts = new UpdateContexts();
    private final ModuleInstallations moduleInstallations = new ModuleInstallations();
    private final ReleaseWaveReader releaseWaveReader = new ReleaseWaveReader(Clock.systemUTC());

    public Updates updatesFor(InstalledHomeApp installedHomeApp, UpdatePlaces updatePlaces) {
        Optional<AppVersion> installedVersion = appVersionReader.read(installedHomeApp.coreVersion());
        if (installedVersion.isEmpty()) {
            return new NoUpdates();
        }
        UpdateContext updateContext = updateContexts.contextFor(installedVersion.get(), updatePlaces);
        ModuleVersions moduleVersions = installedHomeApp.moduleVersions();
        CoreUpdates coreUpdates = coreUpdates(updateContext);
        ModuleUpdates moduleUpdates = moduleUpdates(updateContext, moduleVersions);
        ModuleRollback moduleRollback = new ModuleRollback(moduleVersions);
        ApplicationRestart applicationRestart = new ScriptedRestart(updatePlaces);
        UpdateParts updateParts =
                new UpdateParts(coreUpdates, moduleUpdates, moduleVersions, moduleRollback, applicationRestart);
        UpdateMemory updateMemory = updateMemory(updateContext, installedHomeApp.installationHistory());
        return new HomeAppUpdates(updateParts, updateMemory);
    }

    private CoreUpdates coreUpdates(UpdateContext updateContext) {
        UpdatePlaces updatePlaces = updateContext.updatePlaces();
        HttpClient httpClient = updateContext.httpClient();
        ReleaseCatalog releaseCatalog = new GitHubReleaseCatalog(httpClient, updateContext.releaseFeed());
        UpdateCheck updateCheck = new UpdateCheck(releaseCatalog, updateContext.installedVersion());
        InstallerDownload installerDownload = new InstallerDownload(httpClient, updatePlaces.updatesFolder());
        InstallerStart installerStart =
                new InstallerStart(updatePlaces.updatesFolder(), updatePlaces.installedApplication());
        String signerThumbprint = updateContext.updateSettings().signerThumbprint();
        InstallerSignature installerSignature = new InstallerSignature(windowsPowerShell(), signerThumbprint);
        SignedInstallerDownload signedInstallerDownload =
                new SignedInstallerDownload(installerDownload, installerSignature);
        UpdateInstallation updateInstallation = new UpdateInstallation(signedInstallerDownload, installerStart);
        return new CoreUpdates(updateCheck, updateInstallation);
    }

    private ModuleUpdates moduleUpdates(UpdateContext updateContext, ModuleVersions moduleVersions) {
        HttpClient httpClient = updateContext.httpClient();
        ModuleReleaseCatalog moduleReleaseCatalog =
                new GitHubModuleReleaseCatalog(httpClient, updateContext.releaseFeed());
        ModuleUpdateCheck moduleUpdateCheck = new ModuleUpdateCheck(moduleReleaseCatalog, moduleVersions.loaded());
        ModuleInstallation moduleInstallation = moduleInstallations.installationFor(updateContext);
        return new ModuleUpdates(moduleUpdateCheck, moduleInstallation);
    }

    private UpdateMemory updateMemory(UpdateContext updateContext, InstallationHistory installationHistory) {
        UpdatePlaces updatePlaces = updateContext.updatePlaces();
        Path updatesFolder = updatePlaces.updatesFolder();
        VersionMemory putOffVersions = new VersionMemory(updatesFolder.resolve(PUT_OFF_FILE));
        VersionMemory seenAtStart = new VersionMemory(updatesFolder.resolve(SEEN_FILE));
        DismissedUpdates dismissedUpdates = new DismissedUpdates(putOffVersions);
        SeenVersions seenVersions = new SeenVersions(seenAtStart);
        SmallDownload smallDownload = new SmallDownload(updateContext.httpClient());
        ReleaseNotesSource releaseNotesSource = new ReleaseNotesSource(smallDownload);
        Path coreNotesFile = updatePlaces.coreNotesFile();
        Locale locale = Locale.getDefault();
        UpdateNotesSettings notesSettings = new UpdateNotesSettings(coreNotesFile, locale, installationHistory);
        ReleaseWave releaseWave = releaseWaveReader.read(updatePlaces.configFolder());
        return new UpdateMemory(dismissedUpdates, seenVersions, releaseNotesSource, notesSettings, releaseWave);
    }

    private Path windowsPowerShell() {
        String systemRoot = System.getenv().getOrDefault(SYSTEM_ROOT, DEFAULT_SYSTEM_ROOT);
        return Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
    }
}
