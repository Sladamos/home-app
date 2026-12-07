package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.sladamos.HomeApp;
import java.io.IOException;
import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.UnknownHostException;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

class StartFailureReasonsTest {

    private final StartFailureReasons startFailureReasons = new StartFailureReasons();

    @TempDir
    private Path folder;

    @Test
    void recognisesACloudThatCannotBeReachedDeepInsideTheStartFailure() {
        UnknownHostException noAddress = new UnknownHostException("db.example.supabase.co");
        SQLException noConnection = new SQLException("The connection attempt failed.", "08001", noAddress);
        IllegalStateException startFailure = new IllegalStateException("Flyway failed", noConnection);

        assertThat(startFailureReasons.reasonOf(startFailure)).isEqualTo(StartFailureReason.CLOUD_UNREACHABLE);
    }

    @Test
    void recognisesTheAnswerOfASleepingSupabaseProject() {
        SQLException sleeping = new SQLException("FATAL: Tenant or user not found", "XX000");
        IllegalStateException startFailure = new IllegalStateException("Failed to initialize pool", sleeping);

        assertThat(startFailureReasons.reasonOf(startFailure)).isEqualTo(StartFailureReason.CLOUD_UNREACHABLE);
    }

    @Test
    void leavesOtherFailuresUnknown() {
        IllegalStateException locked = new IllegalStateException("Database may be already in use");

        assertThat(startFailureReasons.reasonOf(locked)).isEqualTo(StartFailureReason.UNKNOWN);
    }

    @Test
    void recognisesARealStartAgainstADatabaseThatDoesNotAnswer() throws IOException {
        int closedPort = closedPort();
        SpringApplication application = new SpringApplication(HomeApp.class);

        Throwable startFailure = catchThrowable(() -> application.run(
                startArguments("jdbc:postgresql://127.0.0.1:" + closedPort + "/library", "org.postgresql.Driver")));

        assertThat(startFailure).isNotNull();
        assertThat(startFailureReasons.reasonOf(startFailure)).isEqualTo(StartFailureReason.CLOUD_UNREACHABLE);
        assertThat(startFailure).hasRootCauseInstanceOf(ConnectException.class);
    }

    @Test
    void startsAgainInTheSameProgramAfterTheCloudWokeUp() throws IOException {
        int closedPort = closedPort();
        SpringApplication application = new SpringApplication(HomeApp.class);
        String awakeDatabase = "jdbc:h2:file:" + folder.resolve("library") + ";MODE=PostgreSQL";

        Throwable firstStart = catchThrowable(() -> application.run(
                startArguments("jdbc:postgresql://127.0.0.1:" + closedPort + "/library", "org.postgresql.Driver")));
        try (ConfigurableApplicationContext context = application.run(startArguments(awakeDatabase, "org.h2.Driver"))) {

            assertThat(firstStart).isNotNull();
            assertThat(context.isRunning()).isTrue();
        }
    }

    private String[] startArguments(String databaseUrl, String driver) {
        return new String[] {
            "--LOCALAPPDATA=" + folder,
            "--spring.profiles.active=local",
            "--server.port=0",
            "--spring.datasource.url=" + databaseUrl,
            "--spring.datasource.driver-class-name=" + driver,
            "--spring.datasource.hikari.connection-timeout=2000",
            "--logging.file.name=",
            "--books.covers.directory=" + folder.resolve("images"),
            "--books.backup.directory=" + folder.resolve("backup")
        };
    }

    private int closedPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
