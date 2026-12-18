package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.DesktopNoticeSink;
import com.sladamos.core.module.choice.application.ModuleManager;
import java.net.ConnectException;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DesktopStartTest {

    private static final URI ADDRESS = URI.create("http://localhost:41810/");

    @TempDir
    private Path folder;

    private final List<InstanceRegistry> instanceRegistries = new ArrayList<>();

    @AfterEach
    void releaseLocks() {
        instanceRegistries.forEach(InstanceRegistry::release);
    }

    @Test
    void firstLaunchStartsTheApplicationAndShowsIt() {
        RecordingDesktopShell desktopShell = new RecordingDesktopShell();
        CountingApplicationStarter applicationStarter = new CountingApplicationStarter();
        DesktopStart desktopStart = new DesktopStart(registry(), desktopShell);

        desktopStart.launch(applicationStarter);

        assertThat(desktopShell.startsShown).isEqualTo(1);
        assertThat(applicationStarter.starts).isEqualTo(1);
        assertThat(desktopShell.welcomed).containsExactly(ADDRESS);
        assertThat(desktopShell.failures).isEmpty();
        assertThat(registry().runningAddress()).contains(ADDRESS);
    }

    @Test
    void secondLaunchOpensTheRunningApplicationInsteadOfStartingAnother() {
        DesktopStart firstStart = new DesktopStart(registry(), new RecordingDesktopShell());
        firstStart.launch(new CountingApplicationStarter());
        RecordingDesktopShell desktopShell = new RecordingDesktopShell();
        CountingApplicationStarter applicationStarter = new CountingApplicationStarter();
        DesktopStart secondStart = new DesktopStart(registry(), desktopShell);

        secondStart.launch(applicationStarter);

        assertThat(applicationStarter.starts).isZero();
        assertThat(desktopShell.welcomed).isEmpty();
        assertThat(desktopShell.opened).containsExactly(ADDRESS);
    }

    @Test
    void secondLaunchWhileTheFirstIsStillStartingOpensNothing() {
        InstanceRegistry startingInstance = registry();
        startingInstance.claim();
        RecordingDesktopShell desktopShell = new RecordingDesktopShell();
        CountingApplicationStarter applicationStarter = new CountingApplicationStarter();
        DesktopStart secondStart = new DesktopStart(registry(), desktopShell);

        secondStart.launch(applicationStarter);

        assertThat(applicationStarter.starts).isZero();
        assertThat(desktopShell.opened).isEmpty();
    }

    @Test
    void tellsThePersonWhenTheApplicationCannotStart() {
        RecordingDesktopShell desktopShell = new RecordingDesktopShell();
        DesktopStart desktopStart = new DesktopStart(registry(), desktopShell);
        ApplicationStarter brokenStarter = new FailingApplicationStarter();

        assertThatThrownBy(() -> desktopStart.launch(brokenStarter)).isInstanceOf(IllegalStateException.class);
        assertThat(desktopShell.failures).containsExactly(StartFailureReason.UNKNOWN);
        assertThat(desktopShell.welcomed).isEmpty();
    }

    @Test
    void triesAgainWhenThePersonWokeTheCloudUp() {
        RecordingDesktopShell desktopShell = new RecordingDesktopShell(FailureAnswer.TRY_AGAIN);
        SleepingCloudStarter applicationStarter = new SleepingCloudStarter();
        DesktopStart desktopStart = new DesktopStart(registry(), desktopShell);

        desktopStart.launch(applicationStarter);

        assertThat(applicationStarter.starts).isEqualTo(2);
        assertThat(desktopShell.failures).containsExactly(StartFailureReason.CLOUD_UNREACHABLE);
        assertThat(desktopShell.startsShown).isEqualTo(2);
        assertThat(desktopShell.welcomed).containsExactly(ADDRESS);
    }

    @Test
    void givesUpWhenThePersonClosesTheWindowOfASleepingCloud() {
        RecordingDesktopShell desktopShell = new RecordingDesktopShell(FailureAnswer.CLOSE);
        SleepingCloudStarter applicationStarter = new SleepingCloudStarter();
        DesktopStart desktopStart = new DesktopStart(registry(), desktopShell);

        assertThatThrownBy(() -> desktopStart.launch(applicationStarter)).isInstanceOf(IllegalStateException.class);
        assertThat(applicationStarter.starts).isEqualTo(1);
        assertThat(desktopShell.welcomed).isEmpty();
    }

    private InstanceRegistry registry() {
        InstanceRegistry instanceRegistry = new InstanceRegistry(new HomeAppFolder(folder));
        instanceRegistries.add(instanceRegistry);
        return instanceRegistry;
    }

    private static class CountingApplicationStarter implements ApplicationStarter {

        private int starts;

        @Override
        public RunningApplication start() {
            starts++;
            return new FixedRunningApplication();
        }
    }

    private static class FailingApplicationStarter implements ApplicationStarter {

        @Override
        public RunningApplication start() {
            throw new IllegalStateException("database is locked by another program");
        }
    }

    private static class SleepingCloudStarter implements ApplicationStarter {

        private int starts;

        @Override
        public RunningApplication start() {
            starts++;
            if (starts == 1) {
                ConnectException refused = new ConnectException("Connection refused");
                throw new IllegalStateException("Failed to initialize the database", refused);
            }
            return new FixedRunningApplication();
        }
    }

    private static class FixedRunningApplication implements RunningApplication {

        @Override
        public URI address() {
            return ADDRESS;
        }

        @Override
        public void showNotices(DesktopNoticeSink sink) {}

        @Override
        public void letChooseModules(ModuleManager moduleManager) {}

        @Override
        public void close() {}
    }

    private static class RecordingDesktopShell implements DesktopShell {

        private final List<URI> welcomed = new ArrayList<>();
        private final List<URI> opened = new ArrayList<>();
        private final List<StartFailureReason> failures = new ArrayList<>();
        private final FailureAnswer answer;
        private int startsShown;

        private RecordingDesktopShell() {
            this(FailureAnswer.CLOSE);
        }

        private RecordingDesktopShell(FailureAnswer answer) {
            this.answer = answer;
        }

        @Override
        public void starting() {
            startsShown++;
        }

        @Override
        public FailureAnswer startFailed(StartFailureReason reason) {
            failures.add(reason);
            return answer;
        }

        @Override
        public void welcome(RunningApplication runningApplication) {
            welcomed.add(runningApplication.address());
        }

        @Override
        public void open(URI address) {
            opened.add(address);
        }
    }
}
