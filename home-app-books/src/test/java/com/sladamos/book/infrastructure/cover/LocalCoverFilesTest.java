package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalCoverFilesTest {

    @TempDir
    private Path temporaryDirectory;

    @Test
    void shouldWriteReadAndDeleteFilesInNewDirectory() {
        Path coverDirectory = temporaryDirectory.resolve("covers");
        LocalCoverFiles localCoverFiles = new LocalCoverFiles(coverDirectory);

        localCoverFiles.write("a-full.jpg", new byte[] {1, 2});

        assertThat(localCoverFiles.read("a-full.jpg"))
                .hasValueSatisfying(bytes -> assertThat(bytes).containsExactly(1, 2));
        localCoverFiles.delete("a-full.jpg");
        localCoverFiles.delete("a-full.jpg");
        assertThat(localCoverFiles.read("a-full.jpg")).isEmpty();
        assertThat(coverDirectory).isEmptyDirectory();
    }

    @Test
    void shouldReportFileSystemFailures() throws IOException {
        Path blockingFile = Files.writeString(temporaryDirectory.resolve("blocked"), "file, not a directory");
        LocalCoverFiles blocked = new LocalCoverFiles(blockingFile);
        assertThatThrownBy(() -> blocked.write("a-full.jpg", new byte[] {1})).isInstanceOf(UncheckedIOException.class);

        LocalCoverFiles localCoverFiles = new LocalCoverFiles(temporaryDirectory);
        Path fileAsDirectory = Files.createDirectory(temporaryDirectory.resolve("b-full.jpg"));
        Files.writeString(fileAsDirectory.resolve("inside"), "keeps the directory non-empty");

        assertThatThrownBy(() -> localCoverFiles.read("b-full.jpg")).isInstanceOf(UncheckedIOException.class);
        assertThatThrownBy(() -> localCoverFiles.delete("b-full.jpg")).isInstanceOf(UncheckedIOException.class);
    }
}
