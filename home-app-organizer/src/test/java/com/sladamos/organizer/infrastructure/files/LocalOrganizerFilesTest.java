package com.sladamos.organizer.infrastructure.files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalOrganizerFilesTest {

    private static final OrganizerFile PHOTO = new OrganizerFile("proofs/a.jpg", "image/jpeg");

    @TempDir
    private Path folder;

    @Test
    void writesReadsAndDeletesAFileInItsFolder() {
        LocalOrganizerFiles files = new LocalOrganizerFiles(folder);

        files.write(PHOTO, new byte[] {1, 2});

        assertThat(files.read(PHOTO))
                .hasValueSatisfying(bytes -> assertThat(bytes).containsExactly(1, 2));
        files.delete(PHOTO);
        files.delete(PHOTO);
        assertThat(files.read(PHOTO)).isEmpty();
    }

    @Test
    void tellsThatTheFolderCannotBeUsed() throws IOException {
        Path taken = Files.writeString(folder.resolve("taken"), "a file, not a folder");

        assertThatThrownBy(() -> new LocalOrganizerFiles(taken).write(PHOTO, new byte[] {1}))
                .isInstanceOf(OrganizerStorageException.class)
                .hasMessage("organizer.proof.storage");
    }
}
