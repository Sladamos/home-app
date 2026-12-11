package com.sladamos.book.application.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.statistics.InMemoryReadingStatistics;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookSnapshot;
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
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LibraryBackupServiceTest {

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();

    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();

    private final RememberingBackupFormat backupFormat = new RememberingBackupFormat(LibraryFileFormat.ZIP);

    private final RememberingBackupFormat spreadsheetFormat = new RememberingBackupFormat(LibraryFileFormat.XLSX);

    private final LibraryBackupService libraryBackupService = new LibraryBackupService(
            bookRepository,
            seriesRepository,
            coverStorage,
            List.of(backupFormat, spreadsheetFormat),
            new InMemoryReadingStatistics().historyBackup(),
            new LibraryRestorePlanner(bookRepository, seriesRepository, new BlankPartsMerge()));

    private static final ExportLibraryCommand ZIP_EXPORT =
            new ExportLibraryCommand(LibraryFileFormat.ZIP, TableLanguage.EN);

    private static final ExportLibraryCommand SPREADSHEET_EXPORT =
            new ExportLibraryCommand(LibraryFileFormat.XLSX, TableLanguage.PL);

    private static final byte[] ZIP_FILE = {1};

    private static final byte[] SPREADSHEET_FILE = {2};

    private static class RememberingBackupFormat implements BackupFormat {

        private final LibraryFileFormat format;

        private BackedUpLibrary library;

        private List<BackedUpBook> books;

        private TableLanguage language;

        RememberingBackupFormat(LibraryFileFormat format) {
            this.format = format;
        }

        @Override
        public LibraryFileFormat format() {
            return format;
        }

        @Override
        public boolean reads(byte[] file) {
            return file.length == 1 && file[0] == (format == LibraryFileFormat.ZIP ? 1 : 2);
        }

        @Override
        public void write(LibraryExport export, OutputStream output) {
            this.library = export.library();
            this.books = export.library().books();
            this.language = export.language();
        }

        @Override
        public BackedUpLibrary read(byte[] file) {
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

        libraryBackupService.export(ZIP_EXPORT, new ByteArrayOutputStream());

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
        libraryBackupService.export(ZIP_EXPORT, new ByteArrayOutputStream());
        CoverId currentCover = coverStorage.store(new byte[] {9});
        book.changeCover(currentCover);
        book.retitle(new Title("Zmieniony tytuł"));

        RestoredLibrary restored = libraryBackupService.restore(new RestoreLibraryCommand(ZIP_FILE));

        Book restoredBook = bookRepository.get(book.id());
        assertThat(restored.books()).containsExactly(new RestoredBook(book.id(), new Title("Diuna"), false));
        assertThat(restoredBook.title()).isEqualTo(new Title("Diuna"));
        assertThat(restoredBook.rating()).contains(new Rating(5));
        assertThat(coverStorage.load(currentCover, CoverVariant.FULL)).isEmpty();
        assertThat(coverStorage.load(restoredBook.cover().orElseThrow(), CoverVariant.FULL))
                .hasValueSatisfying(image -> assertThat(image).containsExactly(1));
    }

    @Test
    void shouldRestoreBooksMissingFromTheLibrary() {
        Book book = storedBook("Diuna");
        libraryBackupService.export(ZIP_EXPORT, new ByteArrayOutputStream());
        bookRepository.remove(book);

        libraryBackupService.restore(new RestoreLibraryCommand(ZIP_FILE));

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
        libraryBackupService.export(ZIP_EXPORT, new ByteArrayOutputStream());
        InMemorySeriesRepository otherLibrary = new InMemorySeriesRepository();
        Series sameName = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("DIUNA"), Set.of());
        otherLibrary.save(sameName);
        LibraryBackupService otherBackupService = new LibraryBackupService(
                bookRepository,
                otherLibrary,
                coverStorage,
                List.of(backupFormat),
                new InMemoryReadingStatistics().historyBackup(),
                new LibraryRestorePlanner(bookRepository, otherLibrary, new BlankPartsMerge()));

        otherBackupService.restore(new RestoreLibraryCommand(ZIP_FILE));

        assertThat(otherLibrary.all()).containsExactly(sameName);
        assertThat(bookRepository.get(book.id()).series())
                .map(SeriesPlacement::series)
                .contains(sameName.id());
    }

    @Test
    void shouldExportAndRestoreSeries() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Diuna"), Set.of(new Genre("SF")));
        seriesRepository.save(dune);
        libraryBackupService.export(ZIP_EXPORT, new ByteArrayOutputStream());
        seriesRepository.save(new Series(dune.id(), new SeriesName("Zmieniona"), Set.of()));

        libraryBackupService.restore(new RestoreLibraryCommand(ZIP_FILE));

        assertThat(seriesRepository.get(dune.id()).name()).isEqualTo(new SeriesName("Diuna"));
    }

    @Test
    void shouldExportASpreadsheetWithoutCoversInTheChosenLanguage() {
        Book withCover = storedBook("Diuna");
        withCover.changeCover(coverStorage.store(new byte[] {1, 2, 3}));

        libraryBackupService.export(SPREADSHEET_EXPORT, new ByteArrayOutputStream());

        assertThat(spreadsheetFormat.books).singleElement().satisfies(book -> assertThat(book.cover())
                .isNull());
        assertThat(spreadsheetFormat.library.withCovers()).isFalse();
        assertThat(spreadsheetFormat.language).isEqualTo(TableLanguage.PL);
        assertThat(backupFormat.library).isNull();
    }

    @Test
    void shouldKeepTheCoverWhenASpreadsheetReplacesABook() {
        Book book = storedBook("Diuna");
        libraryBackupService.export(SPREADSHEET_EXPORT, new ByteArrayOutputStream());
        CoverId currentCover = coverStorage.store(new byte[] {9});
        book.changeCover(currentCover);
        book.retitle(new Title("Zmieniony tytuł"));

        libraryBackupService.restore(new RestoreLibraryCommand(SPREADSHEET_FILE));

        Book restoredBook = bookRepository.get(book.id());
        assertThat(restoredBook.title()).isEqualTo(new Title("Diuna"));
        assertThat(restoredBook.cover()).contains(currentCover);
        assertThat(coverStorage.load(currentCover, CoverVariant.FULL)).isPresent();
    }

    @Test
    void shouldKeepEveryPartOfABookThatTheSheetLeavesBlank() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Diuna"), Set.of(new Genre("SF")));
        seriesRepository.save(dune);
        Book book = storedBook("Diuna");
        book.rate(new Rating(5));
        book.placeInSeries(new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 1)));
        BookSnapshot current = book.snapshot();
        loadedSheet(sheetRow(book, "Dune", EnumSet.complementOf(EnumSet.of(BookPart.TITLE))));

        libraryBackupService.restore(new RestoreLibraryCommand(SPREADSHEET_FILE));

        Book restored = bookRepository.get(book.id());
        assertThat(restored.title()).isEqualTo(new Title("Dune"));
        assertThat(restored.snapshot())
                .usingRecursiveComparison()
                .ignoringFields("title")
                .isEqualTo(current);
    }

    @Test
    void shouldReplaceThePartsThatTheSheetFillsIn() {
        Book book = storedBook("Diuna");
        book.rate(new Rating(5));
        loadedSheet(sheetRow(book, "Diuna", EnumSet.noneOf(BookPart.class)));

        libraryBackupService.restore(new RestoreLibraryCommand(SPREADSHEET_FILE));

        assertThat(bookRepository.get(book.id()).rating()).isEmpty();
    }

    @Test
    void shouldAddABookThatIsOnlyInTheSheetDespiteItsBlankParts() {
        Book book = storedBook("Diuna");
        loadedSheet(sheetRow(book, "Diuna", EnumSet.of(BookPart.RATING, BookPart.SERIES)));
        bookRepository.remove(book);

        libraryBackupService.restore(new RestoreLibraryCommand(SPREADSHEET_FILE));

        assertThat(bookRepository.findById(book.id())).isPresent();
    }

    @Test
    void shouldNotChangeAnExistingSeriesWhenASheetNamesIt() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Diuna"), Set.of(new Genre("SF")));
        seriesRepository.save(dune);
        Series namedInSheet = new Series(dune.id(), new SeriesName("Diuna"), Set.of());
        spreadsheetFormat.library = new BackedUpLibrary(List.of(namedInSheet), List.of(), false, null);

        libraryBackupService.restore(new RestoreLibraryCommand(SPREADSHEET_FILE));

        assertThat(seriesRepository.get(dune.id()).mainGenres()).containsExactly(new Genre("SF"));
    }

    @Test
    void shouldTellWhatASheetWouldChangeWithoutChangingIt() {
        Book changed = storedBook("Diuna");
        changed.rate(new Rating(5));
        Book same = storedBook("Mesjasz Diuny");
        Book onlyInSheet = storedBook("Dzieci Diuny");
        loadedSheet(
                sheetRow(changed, "Dune", EnumSet.of(BookPart.RATING)),
                sheetRow(same, "Mesjasz Diuny", EnumSet.noneOf(BookPart.class)),
                sheetRow(onlyInSheet, "Dzieci Diuny", EnumSet.noneOf(BookPart.class)));
        bookRepository.remove(onlyInSheet);

        LibraryChanges changes = libraryBackupService.changesOf(new RestoreLibraryCommand(SPREADSHEET_FILE));

        assertThat(changes.newBooks()).isEqualTo(1);
        assertThat(changes.replacesCovers()).isFalse();
        assertThat(changes.changedBooks())
                .containsExactly(new ChangedBook(changed.id(), new Title("Diuna"), List.of(BookPart.TITLE)));
        assertThat(bookRepository.get(changed.id()).title()).isEqualTo(new Title("Diuna"));
        assertThat(bookRepository.findById(onlyInSheet.id())).isEmpty();
    }

    private void loadedSheet(BackedUpBook... rows) {
        spreadsheetFormat.library = new BackedUpLibrary(List.of(), List.of(rows), false, null);
    }

    private BackedUpBook sheetRow(Book book, String title, Set<BookPart> blankParts) {
        InitialBookState written = new InitialBookState(new Title(title), book.authors());
        return new BackedUpBook(new Book(book.id(), written).snapshot(), null, blankParts);
    }

    @Test
    void shouldRefuseAFileThatNoFormatReads() {
        RestoreLibraryCommand command = new RestoreLibraryCommand(new byte[] {7, 7});

        assertThatThrownBy(() -> libraryBackupService.restore(command))
                .isInstanceOf(InvalidValueException.class)
                .hasMessageContaining("book.backup.format");
    }
}
