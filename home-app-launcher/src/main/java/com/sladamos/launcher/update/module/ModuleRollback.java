package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.module.ModuleShelf;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleRollback {

    private static final Logger log = LoggerFactory.getLogger(ModuleRollback.class);
    public static final String REJECTED_MARK = ModuleShelf.REJECTED_MARK;
    private static final String REJECTED = ".rejected";

    private final ModuleVersions moduleVersions;

    public ModuleRollback(ModuleVersions moduleVersions) {
        this.moduleVersions = moduleVersions;
    }

    public Optional<ModuleStep> stepBack() {
        Optional<ModulePackage> untried =
                moduleVersions.loaded().stream().filter(this::isUntried).findFirst();
        return untried.flatMap(this::previousStep);
    }

    public Optional<ModuleStep> stepBackFrom(ModulePackage brokenModule) {
        return isUntried(brokenModule) ? previousStep(brokenModule) : Optional.empty();
    }

    public void rejectAndStepBack(ModuleStep moduleStep) {
        Path untriedFolder = moduleStep.rejected().folder();
        Path rejectedFolder = untriedFolder.resolveSibling(untriedFolder.getFileName() + REJECTED);
        try {
            Files.move(untriedFolder, rejectedFolder, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            markRejected(untriedFolder, exception);
        }
        log.info(
                    "Going back from {} {} to {}",
                    moduleStep.rejected().id(),
                    moduleStep.rejected().version().text(),
                moduleStep.previous().version().text());
    }

    private void markRejected(Path untriedFolder, IOException moveFailure) {
        log.info("Could not move {} aside ({}); marking it as rejected", untriedFolder, moveFailure.getMessage());
        try {
            Files.writeString(untriedFolder.resolve(REJECTED_MARK), "");
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not set aside " + untriedFolder, exception);
        }
    }

    public void confirmStart() {
        List<Path> marks = moduleVersions.loaded().stream()
                .map(loaded -> loaded.folder().resolve(ModuleUnpacking.UNTRIED_MARK))
                .toList();
        for (Path mark : marks) {
            try {
                Files.deleteIfExists(mark);
            } catch (IOException exception) {
                log.warn("Could not remove {}", mark, exception);
            }
        }
    }

    private Optional<ModuleStep> previousStep(ModulePackage untried) {
        AppVersion untriedVersion = untried.version();
        return moduleVersions.available().stream()
                .filter(candidate -> candidate.id().equals(untried.id()))
                .filter(candidate -> untriedVersion.isNewerThan(candidate.version()))
                .max(Comparator.comparing(ModulePackage::version))
                .map(previous -> new ModuleStep(untried, previous));
    }

    private boolean isUntried(ModulePackage modulePackage) {
        Path mark = modulePackage.folder().resolve(ModuleUnpacking.UNTRIED_MARK);
        return Files.exists(mark);
    }
}
