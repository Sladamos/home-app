package com.sladamos.launcher;

import com.sladamos.launcher.module.ModuleFailedException;
import com.sladamos.launcher.module.ModulePackage;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Starts HomeApp again with the earlier version of a module that breaks the start, or without it. */
public class ModuleIsolation implements ApplicationStarter {

    private static final Logger log = LoggerFactory.getLogger(ModuleIsolation.class);
    private static final int MAX_CAUSES = 30;

    private final ModuleIsolationParts parts;
    private final StartFailureReasons startFailureReasons = new StartFailureReasons();
    private List<ModulePackage> modulePackages;

    public ModuleIsolation(ModuleIsolationParts parts, List<ModulePackage> modulePackages) {
        this.parts = parts;
        this.modulePackages = List.copyOf(modulePackages);
    }

    @Override
    public RunningApplication start() {
        try {
            return parts.moduleStarter().start(modulePackages);
        } catch (RuntimeException failure) {
            setAsideTheModuleBehind(failure);
            return start();
        }
    }

    private void setAsideTheModuleBehind(RuntimeException failure) {
        if (startFailureReasons.reasonOf(failure) == StartFailureReason.CLOUD_UNREACHABLE) {
            throw failure;
        }
        Optional<ModulePackage> brokenModule = brokenModuleOf(failure).filter(modulePackages::contains);
        if (brokenModule.isEmpty()) {
            throw failure;
        }
        ModulePackage broken = brokenModule.get();
        Optional<ModulePackage> previous = parts.moduleStepBack().previousOf(broken);
        modulePackages = modulePackages.stream()
                .flatMap(modulePackage -> modulePackage.equals(broken) ? previous.stream() : Stream.of(modulePackage))
                .toList();
        parts.moduleTroubles().add(new ModuleTrouble(broken, previous));
        log.warn(
                "The module {} {} broke the start; starting HomeApp {}",
                broken.id(),
                broken.version().text(),
                previous.map(earlier -> "with its version " + earlier.version().text())
                        .orElse("without it"),
                failure);
    }

    private Optional<ModulePackage> brokenModuleOf(Throwable failure) {
        return Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
                .limit(MAX_CAUSES)
                .filter(ModuleFailedException.class::isInstance)
                .map(ModuleFailedException.class::cast)
                .map(ModuleFailedException::brokenModule)
                .findFirst();
    }
}
