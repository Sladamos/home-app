package com.sladamos.organizer.infrastructure.files;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class S3OrganizerFilesTest {

    private static final OrganizerFile PHOTO = new OrganizerFile("proofs/a.jpg", "image/jpeg");
    private static final int S3_PORT = 9090;

    @Container
    private static final GenericContainer<?> S3 = new GenericContainer<>("adobe/s3mock:5.2.3")
            .withExposedPorts(S3_PORT)
            .waitingFor(Wait.forHttp("/").forPort(S3_PORT).forStatusCode(200));

    private OrganizerS3Properties properties(String bucket) {
        String endpoint = "http://" + S3.getHost() + ":" + S3.getMappedPort(S3_PORT);
        return new OrganizerS3Properties(endpoint, "eu-central-1", bucket, "key", "secret");
    }

    @Test
    void createsItsBucketWithTheFirstFile() {
        try (S3OrganizerFiles files = new S3OrganizerFiles(properties("organizer-first"))) {
            assertThat(files.read(PHOTO)).isEmpty();

            files.write(PHOTO, new byte[] {1, 2});
            files.write(PHOTO, new byte[] {7, 8});

            assertThat(files.read(PHOTO))
                    .hasValueSatisfying(bytes -> assertThat(bytes).containsExactly(7, 8));
        }
    }

    @Test
    void deletesAFileAndIgnoresAMissingOne() {
        try (S3OrganizerFiles files = new S3OrganizerFiles(properties("organizer-deleted"))) {
            files.write(PHOTO, new byte[] {1});

            files.delete(PHOTO);
            files.delete(PHOTO);

            assertThat(files.read(PHOTO)).isEmpty();
        }
    }
}
