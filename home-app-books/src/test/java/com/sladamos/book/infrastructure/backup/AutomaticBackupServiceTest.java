package com.sladamos.book.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.backup.BookArchiveService;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class AutomaticBackupServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final ZipBookArchiveFormat zipBookArchiveFormat =
            new ZipBookArchiveFormat(JsonMapper.builder().build(), new BookArchiveDocumentMapper(clock));

    @TempDir
    private Path backupDirectory;

    private AutomaticBackupService serviceAt(Path directory, Clock time) {
        BookArchiveService bookArchiveService =
                new BookArchiveService(bookRepository, new InMemoryCoverStorage(), zipBookArchiveFormat, time);
        return new AutomaticBackupService(bookArchiveService, directory, time);
    }

    private List<String> filesIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void shouldWriteRestorableArchiveNamedAfterItsTime() throws IOException {
        Book book = new Book(bookRepository.nextId(), new Title("Diuna"), Set.of(new AuthorName("Frank Herbert")));
        bookRepository.save(book);

        Path backup = serviceAt(backupDirectory.resolve("backup"), clock).createBackup();

        assertThat(backup.getFileName()).hasToString("books-20261130-120000.zip");
        assertThat(zipBookArchiveFormat
                        .read(new ByteArrayInputStream(Files.readAllBytes(backup)))
                        .books())
                .extracting(archived -> archived.book().id())
                .containsExactly(book.id());
    }

    @Test
    void shouldKeepOnlyTheNewestBackupsAndOtherFiles() throws IOException {
        Files.writeString(backupDirectory.resolve("notes.txt"), "keep me");
        Files.writeString(backupDirectory.resolve("books-manual.json"), "keep me too");

        for (int day = 0; day < 9; day++) {
            serviceAt(backupDirectory, Clock.offset(clock, Duration.ofDays(day)))
                    .createBackup();
        }

        assertThat(filesIn(backupDirectory))
                .containsExactly(
                        "books-20261202-120000.zip",
                        "books-20261203-120000.zip",
                        "books-20261204-120000.zip",
                        "books-20261205-120000.zip",
                        "books-20261206-120000.zip",
                        "books-20261207-120000.zip",
                        "books-20261208-120000.zip",
                        "books-manual.json",
                        "notes.txt");
    }

    @Test
    void shouldReportUnusableBackupDirectory() throws IOException {
        Path blockingFile = Files.writeString(backupDirectory.resolve("blocked"), "file, not a directory");

        assertThatThrownBy(() -> serviceAt(blockingFile, clock).createBackup())
                .isInstanceOf(UncheckedIOException.class);
    }
}
