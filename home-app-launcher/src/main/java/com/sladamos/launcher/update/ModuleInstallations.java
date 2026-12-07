package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.ModuleDownload;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleSignature;
import com.sladamos.launcher.update.module.ModuleSignerKey;
import com.sladamos.launcher.update.module.ModuleSources;
import com.sladamos.launcher.update.module.ModuleUnpacking;
import java.net.http.HttpClient;
import java.security.PublicKey;

public class ModuleInstallations {

    private final ModuleSignerKey moduleSignerKey = new ModuleSignerKey();

    public ModuleInstallation installationFor(UpdateContext updateContext) {
        UpdatePlaces updatePlaces = updateContext.updatePlaces();
        HttpClient httpClient = updateContext.httpClient();
        InstallerDownload packageDownload = new InstallerDownload(httpClient, updatePlaces.moduleDownloadsFolder());
        SmallDownload smallDownload = new SmallDownload(httpClient);
        ModuleSources moduleSources = new ModuleSources(packageDownload, smallDownload);
        String signerThumbprint = updateContext.updateSettings().signerThumbprint();
        PublicKey signerKey = moduleSignerKey.read(signerThumbprint);
        ModuleSignature moduleSignature = new ModuleSignature(signerKey);
        ModuleDownload moduleDownload = new ModuleDownload(moduleSources, moduleSignature);
        ModuleUnpacking moduleUnpacking = new ModuleUnpacking(updatePlaces.modulesFolder());
        return new ModuleInstallation(moduleDownload, moduleUnpacking);
    }
}
