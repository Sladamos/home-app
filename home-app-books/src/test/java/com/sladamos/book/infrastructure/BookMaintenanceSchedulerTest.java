package com.sladamos.book.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.backup.BlankPartsMerge;
import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.application.backup.LibraryRestorePlanner;
import com.sladamos.book.application.scanner.InMemoryScanRelay;
import com.sladamos.book.application.scanner.ScanSessionService;
import com.sladamos.book.application.scanner.StartScanSessionCommand;
import com.sladamos.book.application.scanner.TextPairingCodePicture;
import com.sladamos.book.application.series.EmptySeriesCleanup;
import com.sladamos.book.application.shelf.ShelfBookQueries;
import com.sladamos.book.application.statistics.InMemoryReadingStatistics;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.infrastructure.backup.AutomaticBackupService;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocumentMapper;
import com.sladamos.book.infrastructure.backup.ReadingHistoryDocumentMapper;
import com.sladamos.book.infrastructure.backup.ZipBackupFormat;
import com.sladamos.book.infrastructure.backup.ZipEntryNames;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class BookMaintenanceSchedulerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    @TempDir
    private Path backupDirectory;

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();

    private final InMemoryScanRelay scanRelay = new InMemoryScanRelay();

    private ScanSessionService scanSessionServiceAt(Clock sessionClock) {
        return new ScanSessionService(
                scanRelay, new TextPairingCodePicture(), new ShelfBookQueries(List.of(), List.of()), sessionClock);
    }

    private Book storedExpiredBook() {
        InitialBookState dune =
                new InitialBookState(new Title("Diuna"), new Authors(Set.of(new AuthorName("Frank Herbert"))));
        Book expired = new Book(bookRepository.nextId(), dune);
        expired.moveToTrash(clock.instant().minus(Duration.ofDays(8)));
        bookRepository.save(expired);
        return expired;
    }

    private BookMaintenanceScheduler schedulerBackingUpTo(Path directory) {
        ZipBackupFormat zipBackupFormat = new ZipBackupFormat(
                JsonMapper.builder().build(),
                new BackedUpBookDocumentMapper(clock),
                new ZipEntryNames(),
                new ReadingHistoryDocumentMapper(),
                clock);
        LibraryBackupService libraryBackupService = new LibraryBackupService(
                bookRepository,
                new InMemorySeriesRepository(),
                coverStorage,
                List.of(zipBackupFormat),
                new InMemoryReadingStatistics().historyBackup(),
                new LibraryRestorePlanner(bookRepository, new InMemorySeriesRepository(), new BlankPartsMerge()));
        AutomaticBackupService automaticBackupService =
                new AutomaticBackupService(libraryBackupService, directory, clock);
        InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();
        BookTrashService bookTrashService = new BookTrashService(
                bookRepository, coverStorage, clock, new EmptySeriesCleanup(seriesRepository, bookRepository));
        return new BookMaintenanceScheduler(
                automaticBackupService,
                bookTrashService,
                scanSessionServiceAt(clock),
                new InMemoryReadingStatistics().bookAwardService(bookRepository, clock));
    }

    @Test
    void shouldBackUpTheLibraryBeforePurgingExpiredTrash() throws IOException {
        Book expired = storedExpiredBook();

        schedulerBackingUpTo(backupDirectory).runMaintenance();

        assertThat(bookRepository.findById(expired.id())).isEmpty();
        try (Stream<Path> backups = Files.list(backupDirectory)) {
            Path backup = backups.findFirst().orElseThrow();
            assertThat(Files.readAllBytes(backup)).isNotEmpty();
        }
    }

    @Test
    void shouldKeepRunningAndKeepTrashWhenBackupFails() throws IOException {
        Book expired = storedExpiredBook();
        Path notADirectory = Files.writeString(backupDirectory.resolve("taken"), "a file, not a directory");
        BookMaintenanceScheduler bookMaintenanceScheduler = schedulerBackingUpTo(notADirectory);

        assertThatCode(bookMaintenanceScheduler::runMaintenance).doesNotThrowAnyException();

        assertThat(bookRepository.findById(expired.id())).isPresent();
    }

    @Test
    void shouldCloseScanSessionsThatExpired() {
        UUID forgotten = UUID.randomUUID();
        Clock twoHoursEarlier = Clock.offset(clock, Duration.ofHours(-2));
        scanSessionServiceAt(twoHoursEarlier).start(new StartScanSessionCommand(forgotten, Optional.empty()));

        schedulerBackingUpTo(backupDirectory).runMaintenance();

        assertThat(scanRelay.opening(forgotten)).isEmpty();
    }
}
