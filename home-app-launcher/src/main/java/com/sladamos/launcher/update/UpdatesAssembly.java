package com.sladamos.launcher.update;

import com.sladamos.launcher.update.github.GitHubModuleReleaseCatalog;
import com.sladamos.launcher.update.github.GitHubReleaseCatalog;
import com.sladamos.launcher.update.github.GitHubReleaseFeed;
import com.sladamos.launcher.update.module.ModuleDownload;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleReleaseCatalog;
import com.sladamos.launcher.update.module.ModuleRollback;
import com.sladamos.launcher.update.module.ModuleSignature;
import com.sladamos.launcher.update.module.ModuleSignerKey;
import com.sladamos.launcher.update.module.ModuleSources;
import com.sladamos.launcher.update.module.ModuleUnpacking;
import com.sladamos.launcher.update.module.ModuleUpdateCheck;
import com.sladamos.launcher.update.module.ModuleUpdates;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.security.PublicKey;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

public class UpdatesAssembly {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final String SYSTEM_ROOT = "SystemRoot";
    private static final String DEFAULT_SYSTEM_ROOT = "C:/Windows";
    private static final String PUT_OFF_FILE = "put-off.properties";
    private static final String SEEN_FILE = "seen.properties";

    private final AppVersionReader appVersionReader = new AppVersionReader();
    private final UpdateSettingsReader updateSettingsReader = new UpdateSettingsReader();
    private final ModuleSignerKey moduleSignerKey = new ModuleSignerKey();

    public Updates updatesFor(InstalledHomeApp installedHomeApp, UpdatePlaces updatePlaces) {
        Optional<AppVersion> installedVersion = appVersionReader.read(installedHomeApp.coreVersion());
        if (installedVersion.isEmpty()) {
            return new NoUpdates();
        }
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        UpdateSettings updateSettings = updateSettingsReader.read();
        AppVersion coreVersion = installedVersion.get();
        GitHubReleaseFeed releaseFeed =
                new GitHubReleaseFeed(updateSettings.releaseSource(), coreVersion.isTestBuild());
        UpdateContext updateContext =
                new UpdateContext(httpClient, updateSettings, releaseFeed, coreVersion, updatePlaces);
        ModuleVersions moduleVersions = installedHomeApp.moduleVersions();
        CoreUpdates coreUpdates = coreUpdates(updateContext);
        ModuleUpdates moduleUpdates = moduleUpdates(updateContext, moduleVersions);
        ModuleRollback moduleRollback = new ModuleRollback(moduleVersions);
        ApplicationRestart applicationRestart = new ScriptedRestart(updatePlaces);
        UpdateParts updateParts =
                new UpdateParts(coreUpdates, moduleUpdates, moduleVersions, moduleRollback, applicationRestart);
        UpdateMemory updateMemory = updateMemory(updateContext);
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
        UpdatePlaces updatePlaces = updateContext.updatePlaces();
        HttpClient httpClient = updateContext.httpClient();
        ModuleReleaseCatalog moduleReleaseCatalog =
                new GitHubModuleReleaseCatalog(httpClient, updateContext.releaseFeed());
        ModuleUpdateCheck moduleUpdateCheck = new ModuleUpdateCheck(moduleReleaseCatalog, moduleVersions.loaded());
        InstallerDownload packageDownload = new InstallerDownload(httpClient, updatePlaces.moduleDownloadsFolder());
        SmallDownload smallDownload = new SmallDownload(httpClient);
        ModuleSources moduleSources = new ModuleSources(packageDownload, smallDownload);
        String signerThumbprint = updateContext.updateSettings().signerThumbprint();
        PublicKey signerKey = moduleSignerKey.read(signerThumbprint);
        ModuleSignature moduleSignature = new ModuleSignature(signerKey);
        ModuleDownload moduleDownload = new ModuleDownload(moduleSources, moduleSignature);
        ModuleUnpacking moduleUnpacking = new ModuleUnpacking(updatePlaces.modulesFolder());
        ModuleInstallation moduleInstallation = new ModuleInstallation(moduleDownload, moduleUnpacking);
        return new ModuleUpdates(moduleUpdateCheck, moduleInstallation);
    }

    private UpdateMemory updateMemory(UpdateContext updateContext) {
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
        return new UpdateMemory(dismissedUpdates, seenVersions, releaseNotesSource, coreNotesFile, locale);
    }

    private Path windowsPowerShell() {
        String systemRoot = System.getenv().getOrDefault(SYSTEM_ROOT, DEFAULT_SYSTEM_ROOT);
        return Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
    }
}
