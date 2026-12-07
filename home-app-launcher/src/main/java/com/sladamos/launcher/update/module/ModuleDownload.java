package com.sladamos.launcher.update.module;

import com.sladamos.launcher.update.DownloadProgress;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleDownload {

    private static final Logger log = LoggerFactory.getLogger(ModuleDownload.class);

    private final ModuleSources moduleSources;
    private final ModuleSignature moduleSignature;

    public ModuleDownload(ModuleSources moduleSources, ModuleSignature moduleSignature) {
        this.moduleSources = moduleSources;
        this.moduleSignature = moduleSignature;
    }

    public Path download(ModuleRelease release, DownloadProgress downloadProgress) {
        Path downloaded = moduleSources.installerDownload().download(release.packageFile(), downloadProgress);
        try {
            byte[] signature = moduleSources.smallDownload().fetch(release.signature());
            moduleSignature.verify(downloaded, signature);
            return downloaded;
        } catch (UpdateFailedException exception) {
            remove(downloaded);
            throw exception;
        }
    }

    public void remove(Path downloaded) {
        try {
            Files.deleteIfExists(downloaded);
        } catch (IOException exception) {
            log.warn("Could not delete the downloaded package {}", downloaded, exception);
        }
    }
}
