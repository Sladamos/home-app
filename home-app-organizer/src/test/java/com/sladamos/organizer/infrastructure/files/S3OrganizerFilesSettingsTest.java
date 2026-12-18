package com.sladamos.organizer.infrastructure.files;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import org.junit.jupiter.api.Test;

class S3OrganizerFilesSettingsTest {

    private static final OrganizerFile PHOTO = new OrganizerFile("proofs/a.jpg", "image/jpeg");

    @Test
    void namesTheMissingSetting() {
        OrganizerS3Properties withoutKey =
                new OrganizerS3Properties("http://localhost:9", "eu-central-1", "organizer", "", "secret");

        assertThatThrownBy(() -> new S3OrganizerFiles(withoutKey))
                .hasMessage("organizer.files.s3.access-key-id must be set to store files in S3");
    }

    @Test
    void tellsThatTheStorageDoesNotAnswer() {
        OrganizerS3Properties unreachable =
                new OrganizerS3Properties("http://localhost:9", "eu-central-1", "organizer", "key", "secret");

        try (S3OrganizerFiles files = new S3OrganizerFiles(unreachable)) {
            assertThatThrownBy(() -> files.write(PHOTO, new byte[] {1})).isInstanceOf(OrganizerStorageException.class);
            assertThatThrownBy(() -> files.read(PHOTO)).isInstanceOf(OrganizerStorageException.class);
            assertThatThrownBy(() -> files.delete(PHOTO)).isInstanceOf(OrganizerStorageException.class);
        }
    }
}
