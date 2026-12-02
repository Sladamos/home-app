package com.sladamos.book.application.backup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LibraryBackupServiceTest {

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();

    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();

    private final RememberingBackupFormat backupFormat = new RememberingBackupFormat();

    private final LibraryBackupService libraryBackupService =
            new LibraryBackupService(bookRepository, seriesRepository, coverStorage, backupFormat);

    private static class RememberingBackupFormat implements BackupFormat {

        private BackedUpLibrary library;

        private List<BackedUpBook> books;

        @Override
        public void write(BackedUpLibrary library, OutputStream output) {
            this.library = library;
            this.books = library.books();
        }

        @Override
        public BackedUpLibrary read(InputStream input) {
            return library;
        }
    }

    private Book storedBook(String title) {
        Book book = new Book(
                bookRepository.nextId(),
                new InitialBookState(new Title(title), new Authors(Set.of(new AuthorName("Frank Herbert")))));
        bookRepository.save(book);
        return book;
    }

    @Test
    void shouldExportEveryBookWithItsFullCover() {
        Book withCover = storedBook("Diuna");
        withCover.changeCover(coverStorage.store(new byte[] {1, 2, 3}));
        Book withoutCover = storedBook("Mesjasz Diuny");

        libraryBackupService.export(new ByteArrayOutputStream());

        assertThat(backupFormat.books)
                .extracting(BackedUpBook::book)
                .containsExactly(withCover.snapshot(), withoutCover.snapshot());
        assertThat(backupFormat.books.get(0).cover()).containsExactly(1, 2, 3);
        assertThat(backupFormat.books.get(1).cover()).isNull();
    }

    @Test
    void shouldRestoreBooksReplacingExistingOnesAndTheirCovers() {
        Book book = storedBook("Diuna");
        book.changeCover(coverStorage.store(new byte[] {1}));
        book.rate(new Rating(5));
        libraryBackupService.export(new ByteArrayOutputStream());
        CoverId currentCover = coverStorage.store(new byte[] {9});
        book.changeCover(currentCover);
        book.retitle(new Title("Zmieniony tytuł"));

        int restored = libraryBackupService.restore(new RestoreLibraryCommand(new ByteArrayInputStream(new byte[0])));

        Book restoredBook = bookRepository.get(book.id());
        assertThat(restored).isOne();
        assertThat(restoredBook.title()).isEqualTo(new Title("Diuna"));
        assertThat(restoredBook.rating()).contains(new Rating(5));
        assertThat(coverStorage.load(currentCover, CoverVariant.FULL)).isEmpty();
        assertThat(coverStorage.load(restoredBook.cover().orElseThrow(), CoverVariant.FULL))
                .hasValueSatisfying(image -> assertThat(image).containsExactly(1));
    }

    @Test
    void shouldRestoreBooksMissingFromTheLibrary() {
        Book book = storedBook("Diuna");
        libraryBackupService.export(new ByteArrayOutputStream());
        bookRepository.remove(book);

        libraryBackupService.restore(new RestoreLibraryCommand(new ByteArrayInputStream(new byte[0])));

        assertThat(bookRepository.findById(book.id())).isPresent();
        assertThat(bookRepository.get(book.id()).cover()).isEmpty();
    }

    @Test
    void shouldRestoreSeriesJoiningOneThatHasTheSameNameAlready() {
        Series backedUpSeries =
                new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Diuna"), Set.of(new Genre("SF")));
        seriesRepository.save(backedUpSeries);
        Book book = storedBook("Diuna");
        book.placeInSeries(new SeriesPlacement(backedUpSeries.id(), new SeriesPosition(SeriesSlot.PART, 1)));
        libraryBackupService.export(new ByteArrayOutputStream());
        InMemorySeriesRepository otherLibrary = new InMemorySeriesRepository();
        Series sameName = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("DIUNA"), Set.of());
        otherLibrary.save(sameName);
        LibraryBackupService otherBackupService =
                new LibraryBackupService(bookRepository, otherLibrary, coverStorage, backupFormat);

        otherBackupService.restore(new RestoreLibraryCommand(new ByteArrayInputStream(new byte[0])));

        assertThat(otherLibrary.all()).containsExactly(sameName);
        assertThat(bookRepository.get(book.id()).series())
                .map(SeriesPlacement::series)
                .contains(sameName.id());
    }

    @Test
    void shouldExportAndRestoreSeries() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Diuna"), Set.of(new Genre("SF")));
        seriesRepository.save(dune);
        libraryBackupService.export(new ByteArrayOutputStream());
        seriesRepository.save(new Series(dune.id(), new SeriesName("Zmieniona"), Set.of()));

        libraryBackupService.restore(new RestoreLibraryCommand(new ByteArrayInputStream(new byte[0])));

        assertThat(seriesRepository.get(dune.id()).name()).isEqualTo(new SeriesName("Diuna"));
    }
}
