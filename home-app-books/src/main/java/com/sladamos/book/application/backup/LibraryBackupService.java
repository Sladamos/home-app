package com.sladamos.book.application.backup;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.details.BookDetails;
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
    private final BackupFormat backupFormat;

    public LibraryBackupService(
            BookRepository bookRepository,
            SeriesRepository seriesRepository,
            CoverStorage coverStorage,
            BackupFormat backupFormat) {
        this.bookRepository = bookRepository;
        this.seriesRepository = seriesRepository;
        this.coverStorage = coverStorage;
        this.backupFormat = backupFormat;
    }

    @Transactional(readOnly = true)
    public void export(OutputStream output) {
        List<Book> library = bookRepository.all();
        List<BackedUpBook> books = library.stream().map(this::backedUp).toList();
        List<Series> series = seriesRepository.all();
        BackedUpLibrary backedUpLibrary = new BackedUpLibrary(series, books);
        backupFormat.write(backedUpLibrary, output);
    }

    public int restore(RestoreLibraryCommand command) {
        BackedUpLibrary library = backupFormat.read(command.archive());
        Map<SeriesId, SeriesId> restoredSeries = new HashMap<>();
        library.series().forEach(series -> restoredSeries.put(series.id(), restore(series)));
        library.books().forEach(book -> restore(book, restoredSeries));
        return library.books().size();
    }

    private BackedUpBook backedUp(Book book) {
        BookSnapshot snapshot = book.snapshot();
        byte[] cover = book.cover()
                .flatMap(coverId -> coverStorage.load(coverId, CoverVariant.FULL))
                .orElse(null);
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

    private void restore(BackedUpBook backedUp, Map<SeriesId, SeriesId> restoredSeries) {
        BookSnapshot snapshot = withRestoredSeries(backedUp.book(), restoredSeries);
        Optional<Book> existing = bookRepository.findById(snapshot.id());
        existing.flatMap(Book::cover).ifPresent(coverStorage::remove);
        CoverId cover =
                Optional.ofNullable(backedUp.cover()).map(coverStorage::store).orElse(null);
        BookSnapshot restoredState = snapshot.withCover(cover);
        Book restored = new Book(restoredState);
        bookRepository.save(restored);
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
}
