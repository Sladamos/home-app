package com.sladamos.book.application.backup;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesRepository;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    public LibraryBackupService(
            BookRepository bookRepository,
            SeriesRepository seriesRepository,
            CoverStorage coverStorage,
            List<BackupFormat> backupFormats,
            ReadingHistoryBackup readingHistoryBackup) {
        this.bookRepository = bookRepository;
        this.seriesRepository = seriesRepository;
        this.coverStorage = coverStorage;
        this.backupFormats = List.copyOf(backupFormats);
        this.readingHistoryBackup = readingHistoryBackup;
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
        BackupFormat backupFormat = backupFormats.stream()
                .filter(format -> format.reads(command.file()))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("book.backup.format"));
        BackedUpLibrary library = backupFormat.read(command.file());
        Map<SeriesId, SeriesId> restoredSeries = new HashMap<>();
        library.series().forEach(series -> restoredSeries.put(series.id(), restore(series)));
        RestoredPlaces places = new RestoredPlaces(restoredSeries, library.withCovers());
        library.books().forEach(book -> restore(book, places));
        readingHistoryBackup.restore(library.readingHistory());
        List<RestoredBook> restoredBooks = library.books().stream()
                .map(BackedUpBook::book)
                .map(book -> new RestoredBook(
                        book.id(), book.title(), book.details().edition().isbn() != null))
                .toList();
        return new RestoredLibrary(restoredBooks);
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

    private SeriesId restore(Series backedUp) {
        Optional<Series> sameName = seriesRepository.findNamed(backedUp.name());
        boolean takenByOther =
                sameName.filter(other -> !other.id().equals(backedUp.id())).isPresent();
        if (takenByOther) {
            return sameName.get().id();
        }
        seriesRepository.save(backedUp);
        return backedUp.id();
    }

    private void restore(BackedUpBook backedUp, RestoredPlaces places) {
        BookSnapshot snapshot = withRestoredSeries(backedUp.book(), places.series());
        Optional<CoverId> existingCover = bookRepository.findById(snapshot.id()).flatMap(Book::cover);
        CoverId cover = places.withCovers() ? replacedCover(existingCover, backedUp) : existingCover.orElse(null);
        BookSnapshot restoredState = snapshot.withCover(cover);
        Book restored = new Book(restoredState);
        bookRepository.save(restored);
    }

    private CoverId replacedCover(Optional<CoverId> existingCover, BackedUpBook backedUp) {
        existingCover.ifPresent(coverStorage::remove);
        return Optional.ofNullable(backedUp.cover()).map(coverStorage::store).orElse(null);
    }

    private BookSnapshot withRestoredSeries(BookSnapshot snapshot, Map<SeriesId, SeriesId> restoredSeries) {
        BookDetails details = snapshot.details();
        SeriesPlacement placement = details.series();
        if (placement == null) {
            return snapshot;
        }
        SeriesId series = restoredSeries.get(placement.series());
        SeriesPlacement restoredPlacement = series == null ? null : placement.movedTo(series);
        BookDetails restoredDetails = details.withSeries(restoredPlacement);
        return snapshot.withDetails(restoredDetails);
    }

    private record RestoredPlaces(Map<SeriesId, SeriesId> series, boolean withCovers) {}
}
