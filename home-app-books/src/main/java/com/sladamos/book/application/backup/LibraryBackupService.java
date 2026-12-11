package com.sladamos.book.application.backup;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesRepository;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LibraryBackupService {

    private final BookRepository bookRepository;
    private final SeriesRepository seriesRepository;
    private final CoverStorage coverStorage;
    private final List<BackupFormat> backupFormats;
    private final ReadingHistoryBackup readingHistoryBackup;
    private final LibraryRestorePlanner libraryRestorePlanner;

    public LibraryBackupService(
            BookRepository bookRepository,
            SeriesRepository seriesRepository,
            CoverStorage coverStorage,
            List<BackupFormat> backupFormats,
            ReadingHistoryBackup readingHistoryBackup,
            LibraryRestorePlanner libraryRestorePlanner) {
        this.bookRepository = bookRepository;
        this.seriesRepository = seriesRepository;
        this.coverStorage = coverStorage;
        this.backupFormats = List.copyOf(backupFormats);
        this.readingHistoryBackup = readingHistoryBackup;
        this.libraryRestorePlanner = libraryRestorePlanner;
    }

    @Transactional(readOnly = true)
    public void export(ExportLibraryCommand command, OutputStream output) {
        BackupFormat backupFormat = formatOf(command.format());
        boolean withCovers = command.format() == LibraryFileFormat.ZIP;
        List<Book> library = bookRepository.all();
        List<BackedUpBook> books =
                library.stream().map(book -> backedUp(book, withCovers)).toList();
        List<Series> series = seriesRepository.all();
        ReadingHistory readingHistory = readingHistoryBackup.current();
        BackedUpLibrary backedUpLibrary = new BackedUpLibrary(series, books, withCovers, readingHistory);
        backupFormat.write(new LibraryExport(backedUpLibrary, command.language()), output);
    }

    public RestoredLibrary restore(RestoreLibraryCommand command) {
        BackedUpLibrary library = libraryIn(command);
        LibraryRestorePlan plan = libraryRestorePlanner.planOf(library);
        plan.series().forEach(seriesRepository::save);
        plan.books().forEach(book -> restore(book, library.withCovers()));
        readingHistoryBackup.restore(library.readingHistory());
        List<RestoredBook> restoredBooks = plan.books().stream()
                .map(PlannedBook::planned)
                .map(book -> new RestoredBook(
                        book.id(), book.title(), book.details().edition().isbn() != null))
                .toList();
        return new RestoredLibrary(restoredBooks);
    }

    @Transactional(readOnly = true)
    public LibraryChanges changesOf(RestoreLibraryCommand command) {
        BackedUpLibrary library = libraryIn(command);
        LibraryRestorePlan plan = libraryRestorePlanner.planOf(library);
        List<ChangedBook> changedBooks = new ArrayList<>();
        int newBooks = 0;
        for (PlannedBook book : plan.books()) {
            if (book.current().isEmpty()) {
                newBooks++;
                continue;
            }
            BookSnapshot current = book.current().get();
            List<BookPart> changedParts = new BookVersions(current, book.planned()).changedParts();
            if (!changedParts.isEmpty()) {
                changedBooks.add(new ChangedBook(current.id(), current.title(), changedParts));
            }
        }
        return new LibraryChanges(newBooks, library.withCovers(), changedBooks);
    }

    private BackedUpLibrary libraryIn(RestoreLibraryCommand command) {
        BackupFormat backupFormat = backupFormats.stream()
                .filter(format -> format.reads(command.file()))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("book.backup.format"));
        return backupFormat.read(command.file());
    }

    private BackupFormat formatOf(LibraryFileFormat format) {
        return backupFormats.stream()
                .filter(candidate -> candidate.format() == format)
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("book.backup.format"));
    }

    private BackedUpBook backedUp(Book book, boolean withCovers) {
        BookSnapshot snapshot = book.snapshot();
        byte[] cover = withCovers
                ? book.cover()
                        .flatMap(coverId -> coverStorage.load(coverId, CoverVariant.FULL))
                        .orElse(null)
                : null;
        return new BackedUpBook(snapshot, cover);
    }

    private void restore(PlannedBook book, boolean withCovers) {
        Optional<CoverId> existingCover = book.current().map(BookSnapshot::cover);
        CoverId cover = withCovers ? replacedCover(existingCover, book.cover()) : existingCover.orElse(null);
        BookSnapshot restoredState = book.planned().withCover(cover);
        Book restored = new Book(restoredState);
        bookRepository.save(restored);
    }

    private CoverId replacedCover(Optional<CoverId> existingCover, byte[] newCover) {
        existingCover.ifPresent(coverStorage::remove);
        return Optional.ofNullable(newCover).map(coverStorage::store).orElse(null);
    }
}
