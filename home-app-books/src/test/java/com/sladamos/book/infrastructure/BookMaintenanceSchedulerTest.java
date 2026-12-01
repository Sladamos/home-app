package com.sladamos.book.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.infrastructure.backup.AutomaticBackupService;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocumentMapper;
import com.sladamos.book.infrastructure.backup.ZipBackupFormat;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class BookMaintenanceSchedulerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    @TempDir
    private Path backupDirectory;

    @Test
    void shouldBackUpTheLibraryBeforePurgingExpiredTrash() throws IOException {
        InMemoryBookRepository bookRepository = new InMemoryBookRepository();
        InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();
        Book expired = new Book(
                bookRepository.nextId(),
                new InitialBookState(new Title("Diuna"), Set.of(new AuthorName("Frank Herbert"))));
        expired.moveToTrash(clock.instant().minus(Duration.ofDays(8)));
        bookRepository.save(expired);
        LibraryBackupService libraryBackupService = new LibraryBackupService(
                bookRepository,
                coverStorage,
                new ZipBackupFormat(JsonMapper.builder().build(), new BackedUpBookDocumentMapper(clock), clock));
        BookMaintenanceScheduler bookMaintenanceScheduler = new BookMaintenanceScheduler(
                new AutomaticBackupService(libraryBackupService, backupDirectory, clock),
                new BookTrashService(bookRepository, coverStorage, clock));

        bookMaintenanceScheduler.runMaintenance();

        assertThat(bookRepository.findById(expired.id())).isEmpty();
        try (Stream<Path> backups = Files.list(backupDirectory)) {
            Path backup = backups.findFirst().orElseThrow();
            assertThat(Files.readAllBytes(backup)).isNotEmpty();
        }
    }
}
