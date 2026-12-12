package com.sladamos.book.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.backup.BackedUpBook;
import com.sladamos.book.application.backup.BlankPartsMerge;
import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.application.backup.LibraryRestorePlanner;
import com.sladamos.book.application.statistics.InMemoryReadingStatistics;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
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

    private final ZipBackupFormat zipBackupFormat = new ZipBackupFormat(
            JsonMapper.builder().build(),
            new BackedUpBookDocumentMapper(clock),
            new ZipEntryNames(),
            new ReadingHistoryDocumentMapper(),
            clock);

    @TempDir
    private Path backupDirectory;

    private AutomaticBackupService serviceAt(Path directory, Clock time) {
        LibraryBackupService libraryBackupService = new LibraryBackupService(
                bookRepository,
                new InMemorySeriesRepository(),
                new InMemoryCoverStorage(),
                List.of(zipBackupFormat),
                new InMemoryReadingStatistics().historyBackup(),
                new LibraryRestorePlanner(bookRepository, new InMemorySeriesRepository(), new BlankPartsMerge()));
        return new AutomaticBackupService(libraryBackupService, directory, time);
    }

    private List<String> filesIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void shouldWriteRestorableArchiveNamedAfterItsTime() throws IOException {
        Book book = new Book(
                bookRepository.nextId(),
                new InitialBookState(new Title("Diuna"), new Authors(Set.of(new AuthorName("Frank Herbert")))));
        bookRepository.save(book);

        Path backup = serviceAt(backupDirectory.resolve("backup"), clock).createBackup();

        assertThat(backup.getFileName()).hasToString("books-20261130-120000.zip");
        byte[] written = Files.readAllBytes(backup);
        List<BackedUpBook> backedUp = zipBackupFormat.read(written).books();
        assertThat(backedUp)
                .extracting(backedUpBook -> backedUpBook.book().id())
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
                        "books-20261207-120000.zip", "books-20261208-120000.zip", "books-manual.json", "notes.txt");
    }

    @Test
    void shouldKeepTwoBackupsOfTodayAndTheNewestOfAnEarlierDay() throws IOException {
        Files.writeString(backupDirectory.resolve("books-20261125-080000.zip"), "older day");
        Files.writeString(backupDirectory.resolve("books-20261128-080000.zip"), "earlier that day");
        Files.writeString(backupDirectory.resolve("books-20261128-200000.zip"), "last of the previous day");

        for (int hour = 0; hour < 4; hour++) {
            serviceAt(backupDirectory, Clock.offset(clock, Duration.ofHours(hour)))
                    .createBackup();
        }

        assertThat(filesIn(backupDirectory))
                .containsExactly("books-20261128-200000.zip", "books-20261130-140000.zip", "books-20261130-150000.zip");
    }

    @Test
    void shouldKeepTwoBackupsWhenAllAreOfToday() throws IOException {
        for (int hour = 0; hour < 4; hour++) {
            serviceAt(backupDirectory, Clock.offset(clock, Duration.ofHours(hour)))
                    .createBackup();
        }

        assertThat(filesIn(backupDirectory)).containsExactly("books-20261130-140000.zip", "books-20261130-150000.zip");
    }

    @Test
    void shouldLeaveArchivesNamedByTheOwner() throws IOException {
        Files.writeString(backupDirectory.resolve("books-manual.zip"), "mine");
        Files.writeString(backupDirectory.resolve("books-before-move.zip"), "mine too");

        serviceAt(backupDirectory, clock).createBackup();

        assertThat(filesIn(backupDirectory))
                .containsExactly("books-20261130-120000.zip", "books-before-move.zip", "books-manual.zip");
    }

    @Test
    void shouldReportUnusableBackupDirectory() throws IOException {
        Path blockingFile = Files.writeString(backupDirectory.resolve("blocked"), "file, not a directory");

        assertThatThrownBy(() -> serviceAt(blockingFile, clock).createBackup())
                .isInstanceOf(UncheckedIOException.class);
    }
}
