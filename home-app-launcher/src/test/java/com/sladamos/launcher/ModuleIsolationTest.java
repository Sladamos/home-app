package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.DesktopNoticeSink;
import com.sladamos.core.module.choice.application.ModuleManager;
import com.sladamos.launcher.module.ModuleFailedException;
import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.AppVersion;
import java.net.ConnectException;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ModuleIsolationTest {

    private static final AppVersion CORE = new AppVersion(2, 7, 0);
    private static final ModulePackage BOOKS = module("books", new AppVersion(2, 6, 1));
    private static final ModulePackage FINANCE = module("finance", new AppVersion(1, 17, 0));
    private static final ModulePackage EARLIER_FINANCE = module("finance", new AppVersion(1, 16, 1));
    private static final ModulePackage ORGANIZER = module("organizer", new AppVersion(1, 6, 1));

    private final RecordingStarter moduleStarter = new RecordingStarter();
    private final Map<ModulePackage, ModulePackage> earlierVersions = new HashMap<>();
    private final List<ModulePackage> setAside = new ArrayList<>();
    private final ModuleTroubles moduleTroubles = new ModuleTroubles();

    @Test
    void startsWithEveryModuleWhenNothingBreaks() {
        RunningApplication runningApplication = isolation(BOOKS, FINANCE).start();

        assertThat(runningApplication).isNotNull();
        assertThat(moduleStarter.starts).containsExactly(List.of(BOOKS, FINANCE));
        assertThat(moduleTroubles.all()).isEmpty();
    }

    @Test
    void goesBackOneVersionOfAModuleThatBreaksTheStart() {
        moduleStarter.broken.add(FINANCE);
        earlierVersions.put(FINANCE, EARLIER_FINANCE);

        isolation(BOOKS, FINANCE, ORGANIZER).start();

        assertThat(moduleStarter.starts)
                .containsExactly(List.of(BOOKS, FINANCE, ORGANIZER), List.of(BOOKS, EARLIER_FINANCE, ORGANIZER));
        assertThat(setAside).containsExactly(FINANCE);
        assertThat(moduleTroubles.all()).containsExactly(new ModuleTrouble(FINANCE, Optional.of(EARLIER_FINANCE)));
    }

    @Test
    void startsWithoutAModuleThatBreaksTheStartAndHasNoEarlierVersion() {
        moduleStarter.broken.add(FINANCE);

        isolation(BOOKS, FINANCE, ORGANIZER).start();

        assertThat(moduleStarter.starts).last().isEqualTo(List.of(BOOKS, ORGANIZER));
        assertThat(moduleTroubles.all()).containsExactly(new ModuleTrouble(FINANCE, Optional.empty()));
    }

    @Test
    void startsWithoutAModuleWhoseEarlierVersionBreaksTheStartToo() {
        moduleStarter.broken.addAll(List.of(FINANCE, EARLIER_FINANCE));
        earlierVersions.put(FINANCE, EARLIER_FINANCE);

        isolation(BOOKS, FINANCE).start();

        assertThat(moduleStarter.starts)
                .containsExactly(List.of(BOOKS, FINANCE), List.of(BOOKS, EARLIER_FINANCE), List.of(BOOKS));
        assertThat(moduleTroubles.all())
                .containsExactly(
                        new ModuleTrouble(FINANCE, Optional.of(EARLIER_FINANCE)),
                        new ModuleTrouble(EARLIER_FINANCE, Optional.empty()));
    }

    @Test
    void setsAsideEveryModuleThatBreaksTheStart() {
        moduleStarter.broken.addAll(List.of(FINANCE, ORGANIZER));

        isolation(BOOKS, FINANCE, ORGANIZER).start();

        assertThat(moduleStarter.starts).last().isEqualTo(List.of(BOOKS));
        assertThat(moduleTroubles.all()).hasSize(2);
    }

    @Test
    void startsWithoutModulesWhenTheOnlyOneBreaksTheStart() {
        moduleStarter.broken.add(BOOKS);

        isolation(BOOKS).start();

        assertThat(moduleStarter.starts).last().isEqualTo(List.of());
    }

    @Test
    void keepsAModuleOutWhenThePersonTriesAgain() {
        moduleStarter.broken.add(FINANCE);
        ModuleIsolation moduleIsolation = isolation(BOOKS, FINANCE);
        moduleIsolation.start();

        moduleIsolation.start();

        assertThat(moduleStarter.starts).last().isEqualTo(List.of(BOOKS));
    }

    @Test
    void leavesAnUnreachableCloudToThePerson() {
        moduleStarter.cloudAsleep = true;
        ModuleIsolation moduleIsolation = isolation(BOOKS, FINANCE);

        assertThatThrownBy(moduleIsolation::start).hasRootCauseInstanceOf(ConnectException.class);
        assertThat(moduleStarter.starts).hasSize(1);
        assertThat(setAside).isEmpty();
        assertThat(moduleTroubles.all()).isEmpty();
    }

    @Test
    void leavesAFailureOfHomeAppItselfToThePerson() {
        moduleStarter.coreBroken = true;
        ModuleIsolation moduleIsolation = isolation(BOOKS, FINANCE);

        assertThatThrownBy(moduleIsolation::start).hasMessage("database is locked by another program");
        assertThat(moduleStarter.starts).hasSize(1);
        assertThat(moduleTroubles.all()).isEmpty();
    }

    @Test
    void givesUpWhenTheBrokenModuleIsNotAmongThoseStarted() {
        moduleStarter.blamesAModuleNotStarted = true;
        ModuleIsolation moduleIsolation = isolation(BOOKS);

        assertThatThrownBy(moduleIsolation::start).isInstanceOf(ModuleFailedException.class);
        assertThat(moduleStarter.starts).hasSize(1);
    }

    private ModuleIsolation isolation(ModulePackage... modulePackages) {
        ModuleStepBack moduleStepBack = brokenModule -> {
            Optional<ModulePackage> earlier = Optional.ofNullable(earlierVersions.get(brokenModule));
            earlier.ifPresent(previous -> setAside.add(brokenModule));
            return earlier;
        };
        ModuleIsolationParts parts = new ModuleIsolationParts(moduleStarter, moduleStepBack, moduleTroubles);
        return new ModuleIsolation(parts, List.of(modulePackages));
    }

    private static ModulePackage module(String id, AppVersion version) {
        Path folder = Path.of("modules", id, version.text());
        return new ModulePackage(new ModuleNames(id, id), id, version, CORE, folder);
    }

    private static class RecordingStarter implements ModuleStarter {

        private final List<List<ModulePackage>> starts = new ArrayList<>();
        private final List<ModulePackage> broken = new ArrayList<>();
        private boolean cloudAsleep;
        private boolean coreBroken;
        private boolean blamesAModuleNotStarted;

        @Override
        public RunningApplication start(List<ModulePackage> modulePackages) {
            starts.add(List.copyOf(modulePackages));
            if (cloudAsleep) {
                ConnectException refused = new ConnectException("Connection refused");
                throw new ModuleFailedException(
                        modulePackages.getFirst(), new IllegalStateException("Failed to reach the database", refused));
            }
            if (coreBroken) {
                throw new IllegalStateException("database is locked by another program");
            }
            if (blamesAModuleNotStarted) {
                throw new ModuleFailedException(FINANCE, new IllegalStateException("broken"));
            }
            Optional<ModulePackage> brokenModule =
                    modulePackages.stream().filter(broken::contains).findFirst();
            if (brokenModule.isPresent()) {
                throw new ModuleFailedException(brokenModule.get(), new IllegalStateException("broken bean"));
            }
            return new StartedApplication();
        }
    }

    private static class StartedApplication implements RunningApplication {

        @Override
        public URI address() {
            return URI.create("http://localhost:41810/");
        }

        @Override
        public void showNotices(DesktopNoticeSink sink) {}

        @Override
        public void letChooseModules(ModuleManager moduleManager) {}

        @Override
        public void close() {}
    }
}
