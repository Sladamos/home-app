package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S3CoverFilesTest {

    private static final String BUCKET = "books";

    private static final String REGION = "eu-central-1";

    private static final String ACCESS_KEY_ID = "access-key-id";

    private static final String SECRET_ACCESS_KEY = "secret-access-key";

    private static final int S3_PORT = 9090;

    @Container
    private static final GenericContainer<?> S3 = new GenericContainer<>("adobe/s3mock:5.2.3")
            .withExposedPorts(S3_PORT)
            .waitingFor(Wait.forHttp("/").forPort(S3_PORT).forStatusCode(200));

    private S3CoverFiles s3CoverFiles;

    private String endpoint() {
        return "http://" + S3.getHost() + ":" + S3.getMappedPort(S3_PORT);
    }

    @BeforeAll
    void createBucket() {
        AwsBasicCredentials credentials = AwsBasicCredentials.create(ACCESS_KEY_ID, SECRET_ACCESS_KEY);
        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(credentials);
        URI endpoint = URI.create(endpoint());
        Region region = Region.of(REGION);
        CreateBucketRequest request =
                CreateBucketRequest.builder().bucket(BUCKET).build();
        try (S3Client administrator = S3Client.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentialsProvider)
                .forcePathStyle(true)
                .build()) {
            administrator.createBucket(request);
        }
    }

    @BeforeEach
    void openClient() {
        S3StorageProperties properties = properties(BUCKET);
        s3CoverFiles = new S3CoverFiles(properties);
    }

    @AfterEach
    void closeClient() {
        s3CoverFiles.close();
    }

    private S3StorageProperties properties(String bucket) {
        return new S3StorageProperties(endpoint(), REGION, bucket, ACCESS_KEY_ID, SECRET_ACCESS_KEY);
    }

    @Test
    void shouldWriteReadAndDeleteFileInFolder() {
        s3CoverFiles.write("covers/a.jpg", new byte[] {1, 2});

        assertThat(s3CoverFiles.read("covers/a.jpg"))
                .hasValueSatisfying(bytes -> assertThat(bytes).containsExactly(1, 2));
        s3CoverFiles.delete("covers/a.jpg");
        assertThat(s3CoverFiles.read("covers/a.jpg")).isEmpty();
    }

    @Test
    void shouldReplaceExistingFile() {
        s3CoverFiles.write("thumbnails/b.jpg", new byte[] {1});
        s3CoverFiles.write("thumbnails/b.jpg", new byte[] {7, 8});

        assertThat(s3CoverFiles.read("thumbnails/b.jpg"))
                .hasValueSatisfying(bytes -> assertThat(bytes).containsExactly(7, 8));
    }

    @Test
    void shouldTreatMissingFileAsEmptyAndIgnoreItsDeletion() {
        assertThat(s3CoverFiles.read("covers/gone.jpg")).isEmpty();
        s3CoverFiles.delete("covers/gone.jpg");
        assertThat(s3CoverFiles.read("covers/gone.jpg")).isEmpty();
    }

    @Test
    void shouldFailWhenBucketDoesNotExist() {
        S3StorageProperties missingBucket = properties("no-such-bucket");
        try (S3CoverFiles unknownBucket = new S3CoverFiles(missingBucket)) {
            assertThatThrownBy(() -> unknownBucket.write("covers/a.jpg", new byte[] {1}))
                    .isInstanceOf(S3Exception.class);
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void shouldRequireEverySetting(String missing) {
        String endpoint = endpoint();
        String user = ACCESS_KEY_ID;
        String password = SECRET_ACCESS_KEY;

        assertThatThrownBy(() -> new S3CoverFiles(new S3StorageProperties(missing, REGION, BUCKET, user, password)))
                .hasMessage("books.covers.s3.endpoint must be set to store covers in S3");
        assertThatThrownBy(() -> new S3CoverFiles(new S3StorageProperties(endpoint, missing, BUCKET, user, password)))
                .hasMessage("books.covers.s3.region must be set to store covers in S3");
        assertThatThrownBy(() -> new S3CoverFiles(new S3StorageProperties(endpoint, REGION, missing, user, password)))
                .hasMessage("books.covers.s3.bucket must be set to store covers in S3");
        assertThatThrownBy(() -> new S3CoverFiles(new S3StorageProperties(endpoint, REGION, BUCKET, missing, password)))
                .hasMessage("books.covers.s3.access-key-id must be set to store covers in S3");
        assertThatThrownBy(() -> new S3CoverFiles(new S3StorageProperties(endpoint, REGION, BUCKET, user, missing)))
                .hasMessage("books.covers.s3.secret-access-key must be set to store covers in S3");
    }
}
