package com.sladamos.launcher.setup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.book.infrastructure.cover.S3CoverFiles;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

@Testcontainers
class CloudSetupTest {

    private static final String BUCKET = "books";
    private static final String REGION = "eu-central-1";
    private static final String ACCESS_KEY_ID = "access-key-id";
    private static final String SECRET_ACCESS_KEY = "secret-access-key";
    private static final int S3_PORT = 9090;

    @Container
    private static final PostgreSQLContainer DATABASE = new PostgreSQLContainer("postgres:17-alpine");

    @Container
    private static final GenericContainer<?> S3 = new GenericContainer<>("adobe/s3mock:5.2.3")
            .withExposedPorts(S3_PORT)
            .waitingFor(Wait.forHttp("/").forPort(S3_PORT).forStatusCode(200));

    private final DatabaseCheck databaseCheck = new DatabaseCheck();
    private final CoverStorageCheck coverStorageCheck = new CoverStorageCheck();

    @TempDir
    private Path folder;

    @BeforeAll
    static void createBucket() {
        AwsBasicCredentials credentials = AwsBasicCredentials.create(ACCESS_KEY_ID, SECRET_ACCESS_KEY);
        try (S3Client administrator = S3Client.builder()
                .endpointOverride(URI.create(s3Endpoint()))
                .region(Region.of(REGION))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .forcePathStyle(true)
                .build()) {
            administrator.createBucket(
                    CreateBucketRequest.builder().bucket(BUCKET).build());
        }
    }

    private static String s3Endpoint() {
        return "http://" + S3.getHost() + ":" + S3.getMappedPort(S3_PORT);
    }

    private DatabaseSettings database() {
        return new DatabaseSettings(DATABASE.getJdbcUrl(), DATABASE.getUsername(), DATABASE.getPassword());
    }

    private CoverStorageSettings coverStorage(String bucket) {
        return new CoverStorageSettings(s3Endpoint(), REGION, bucket, ACCESS_KEY_ID, SECRET_ACCESS_KEY);
    }

    private int closedPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    @Test
    void connectsToARealDatabaseAndTellsWhatIsWrongWithIt() throws IOException {
        String closedDatabase = "jdbc:postgresql://127.0.0.1:" + closedPort() + "/library";

        assertThat(databaseCheck.check(database())).isEqualTo(CheckOutcome.CONNECTED);
        assertThat(databaseCheck.check(new DatabaseSettings(DATABASE.getJdbcUrl(), DATABASE.getUsername(), "zle")))
                .isEqualTo(CheckOutcome.WRONG_PASSWORD);
        assertThat(databaseCheck.check(new DatabaseSettings(closedDatabase, "reader", "secret")))
                .isEqualTo(CheckOutcome.DATABASE_UNREACHABLE);
        assertThat(databaseCheck.check(
                        new DatabaseSettings("jdbc:postgresql://nie-ma-takiego-serwera.invalid:5432/x", "a", "b")))
                .isEqualTo(CheckOutcome.SERVER_NOT_FOUND);
        assertThat(databaseCheck.check(new DatabaseSettings("", "reader", "secret")))
                .isEqualTo(CheckOutcome.MISSING_SETTINGS);
    }

    @Test
    void connectsToARealCoverStorageAndTellsWhatIsWrongWithIt() throws IOException {
        CoverStorageSettings closedStorage = new CoverStorageSettings(
                "http://127.0.0.1:" + closedPort(), REGION, BUCKET, ACCESS_KEY_ID, SECRET_ACCESS_KEY);

        assertThat(coverStorageCheck.check(coverStorage(BUCKET))).isEqualTo(CheckOutcome.CONNECTED);
        assertThat(coverStorageCheck.check(coverStorage("nie-ma-takiego"))).isEqualTo(CheckOutcome.WRONG_BUCKET);
        assertThat(coverStorageCheck.check(closedStorage)).isEqualTo(CheckOutcome.STORAGE_UNREACHABLE);
        assertThat(coverStorageCheck.check(coverStorage(""))).isEqualTo(CheckOutcome.MISSING_SETTINGS);
    }

    @Test
    void startsHomeAppInTheCloudWithTheSettingsTheSetupSaved() {
        Path homeAppFolder = folder.resolve("HomeApp");
        CloudSettings cloudSettings = new CloudSettings(database(), coverStorage(BUCKET), true);
        CloudCheck cloudCheck = new CloudCheck(databaseCheck, coverStorageCheck);
        assertThat(cloudCheck.check(cloudSettings)).isEqualTo(CheckOutcome.CONNECTED);

        new ConfigFiles(homeAppFolder.resolve("config")).writeCloud(cloudSettings);

        SpringApplication application = new SpringApplication(HomeApp.class);
        try (ConfigurableApplicationContext context = application.run(
                "--LOCALAPPDATA=" + folder,
                "--spring.config.import=optional:file:${LOCALAPPDATA}/HomeApp/config/",
                "--server.port=0",
                "--logging.file.name=",
                "--books.backup.directory=" + folder.resolve("backup"))) {
            assertThat(context.getEnvironment().getActiveProfiles()).containsExactly(ConfigFiles.CLOUD_PROFILE);
            assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
                    .isEqualTo(DATABASE.getJdbcUrl());
            assertThat(context.getBeansOfType(S3CoverFiles.class)).hasSize(1);
        }
    }
}
