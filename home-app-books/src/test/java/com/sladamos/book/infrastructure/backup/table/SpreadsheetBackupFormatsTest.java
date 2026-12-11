package com.sladamos.book.infrastructure.backup.table;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.backup.BackedUpBook;
import com.sladamos.book.application.backup.BackedUpLibrary;
import com.sladamos.book.application.backup.BookPart;
import com.sladamos.book.application.backup.LibraryExport;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.ReadingHistory;
import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.book.application.text.WordKeys;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyLentTo;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocumentMapper;
import com.sladamos.book.infrastructure.backup.ZipEntryNames;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.junit.jupiter.api.Test;

class SpreadsheetBackupFormatsTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC);

    private final WordKeys wordKeys = new WordKeys();

    private final TableWords tableWords = new TableWords(wordKeys);

    private final TableValues tableValues = new TableValues();

    private final BackedUpBookDocumentMapper documentMapper = new BackedUpBookDocumentMapper(clock);

    private final LibraryTableReader reader = new LibraryTableReader(
            tableWords,
            tableValues,
            new SeriesCells(tableWords, tableValues),
            new BlankCells(tableWords),
            wordKeys,
            documentMapper,
            clock);

    private final LibraryTableWriter writer = new LibraryTableWriter(tableWords, documentMapper);

    private final ZipEntryNames zipEntryNames = new ZipEntryNames();

    private final CsvText csvText = new CsvText();

    private final XlsxBackupFormat xlsxFormat = new XlsxBackupFormat(zipEntryNames, reader, writer);

    private final CsvBackupFormat csvFormat = new CsvBackupFormat(zipEntryNames, csvText, reader, writer);

    @Test
    void shouldReadAHandMadeSheetWithTheHeaderBelowATitle() throws IOException {
        byte[] sheet = handMadeSheet();

        assertThat(xlsxFormat.reads(sheet)).isTrue();
        assertThat(csvFormat.reads(sheet)).isFalse();
        BackedUpLibrary library = xlsxFormat.read(sheet);

        assertThat(library.withCovers()).isFalse();
        assertThat(library.books()).hasSize(3);
        BookSnapshot forman = library.books().get(0).book();
        assertThat(forman.title()).isEqualTo(new Title("Zostań, jeśli kochasz"));
        assertThat(forman.authors().names()).containsExactly(new AuthorName("Gayle Forman"));
        Edition edition = forman.details().edition();
        assertThat(edition.pageCount()).isEqualTo(new PageCount(248));
        assertThat(edition.publisher()).isEqualTo(new Publisher("Nasza Księgarnia"));
        assertThat(edition.publication()).isEqualTo(new PublicationDate(LocalDate.of(2014, 9, 10)));
        assertThat(edition.binding()).isEqualTo(Binding.PAPERBACK);
        assertThat(edition.language()).isEqualTo(new Language("pl"));
        assertThat(forman.details().coverColor()).isEqualTo(PaletteColor.WHITE.color());
        assertThat(forman.details().genres()).containsExactly(new Genre("Literatura młodzieżowa"));
        assertThat(forman.copy().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(forman.reading().status()).isEqualTo(ReadingStatus.NOT_READ);

        Series series = library.series().getFirst();
        assertThat(library.series()).hasSize(1);
        assertThat(series.name()).isEqualTo(new SeriesName("Jeśli zostanę"));
        assertThat(series.mainGenres()).containsExactly(new Genre("Literatura młodzieżowa"));
        assertThat(forman.details().series())
                .isEqualTo(new SeriesPlacement(series.id(), new SeriesPosition(SeriesSlot.PART, 1)));

        BookSnapshot labyrinth = library.books().get(1).book();
        assertThat(labyrinth.details().edition().publication()).isEqualTo(new PublicationDate(2011));
        assertThat(labyrinth.details().coverColor()).isEqualTo(PaletteColor.YELLOW.color());
        assertThat(labyrinth.details().edition().binding()).isEqualTo(Binding.HARDCOVER);
        assertThat(labyrinth.details().edition().language()).isEqualTo(new Language("la"));

        BookSnapshot unknown = library.books().get(2).book();
        assertThat(unknown.authors().authorship()).isEqualTo(Authorship.UNKNOWN);
        assertThat(unknown.details().edition().pageCount()).isNull();
    }

    @Test
    void shouldGiveTheSameRowTheSameBookWhenTheSheetIsReadAgain() throws IOException {
        byte[] sheet = handMadeSheet();

        List<BookId> first = idsOf(xlsxFormat.read(sheet));
        List<BookId> second = idsOf(xlsxFormat.read(sheet));

        assertThat(second).isEqualTo(first).doesNotHaveDuplicates();
    }

    @Test
    void shouldWriteAndReadBackEveryFieldInBothSpreadsheetFormats() {
        BackedUpLibrary library = libraryWithOneFullBook();

        for (TableLanguage language : TableLanguage.values()) {
            LibraryExport export = new LibraryExport(library, language);
            ByteArrayOutputStream xlsx = new ByteArrayOutputStream();
            ByteArrayOutputStream csv = new ByteArrayOutputStream();
            xlsxFormat.write(export, xlsx);
            csvFormat.write(export, csv);

            assertThat(booksOf(xlsxFormat.read(xlsx.toByteArray())))
                    .usingRecursiveFieldByFieldElementComparatorIgnoringFields("details.series.series")
                    .containsExactlyElementsOf(booksOf(library));
            assertThat(booksOf(csvFormat.read(csv.toByteArray())))
                    .usingRecursiveFieldByFieldElementComparatorIgnoringFields("details.series.series")
                    .containsExactlyElementsOf(booksOf(library));
            assertThat(csvFormat.read(csv.toByteArray()).series())
                    .extracting(Series::name)
                    .containsExactly(new SeriesName("Kroniki Diuny"));
        }
    }

    @Test
    void shouldWritePolishWordsForPolishSheets() {
        LibraryExport export = new LibraryExport(libraryWithOneFullBook(), TableLanguage.PL);
        ByteArrayOutputStream csv = new ByteArrayOutputStream();

        csvFormat.write(export, csv);

        String text = csv.toString(StandardCharsets.UTF_8);
        assertThat(text).startsWith("﻿ID;Tytuł;Autorzy;Gatunki;Seria;Miejsce w serii;Część");
        assertThat(text)
                .contains("Diuna;Frank Herbert;\"Klasyka; SF\";Kroniki Diuny;Część;1;1;2;Rebis;1965-08-01;600;")
                .contains(";Twarda;Angielski;9788375780598;Czerwony;Tak;5;Tak;Pożyczona komuś;Ania;2026-11-01;")
                .contains("\"Opis z \"\"cudzysłowem\"\";\nw dwóch liniach\"");
    }

    @Test
    void shouldReadACommaSeparatedSheetSavedInWindowsEncoding() {
        String text = "Tytuł,Autor,Gatunek,Str.\r\nŻółw,\"Kowalski, Jan\",Baśń,12\r\n";
        byte[] file = text.getBytes(Charset.forName("windows-1250"));

        assertThat(csvFormat.reads(file)).isTrue();
        BookSnapshot book = csvFormat.read(file).books().getFirst().book();

        assertThat(book.title()).isEqualTo(new Title("Żółw"));
        assertThat(book.authors().names()).containsExactly(new AuthorName("Kowalski, Jan"));
        assertThat(book.details().genres()).containsExactly(new Genre("Baśń"));
    }

    @Test
    void shouldReadGenresSeparatedWithCommasAsSeparateGenres() {
        String text = "Tytuł;Autor;Gatunek\nZbrodnia;Kowalski, Jan;\"Kryminał, Thriller; Baśń\"\n";
        byte[] file = text.getBytes(StandardCharsets.UTF_8);

        BookSnapshot book = csvFormat.read(file).books().getFirst().book();

        assertThat(book.authors().names()).containsExactly(new AuthorName("Kowalski, Jan"));
        assertThat(book.details().genres())
                .containsExactlyInAnyOrder(new Genre("Kryminał"), new Genre("Thriller"), new Genre("Baśń"));
    }

    @Test
    void shouldTellWhichPartsOfABookTheSheetLeavesBlank() {
        String text = "Tytuł;Autor;Język;Oprawa;Str.;Czytanie\nDiuna;Frank Herbert;;Twarda;0;\n";

        Set<BookPart> blankParts = blankPartsOf(text);

        assertThat(blankParts)
                .contains(BookPart.LANGUAGE, BookPart.PAGE_COUNT, BookPart.READING, BookPart.SERIES, BookPart.COPY)
                .doesNotContain(BookPart.TITLE, BookPart.AUTHORS, BookPart.BINDING);
    }

    @Test
    void shouldTreatWordsItDoesNotKnowAsBlank() {
        String text = "Tytuł;Autor;Czytanie;Egzemplarz;Kolor;Oprawa\nDiuna;Frank Herbert;kiedyś;gdzieś;mglisty;jakaś\n";

        assertThat(blankPartsOf(text))
                .contains(BookPart.READING, BookPart.COPY, BookPart.COVER_COLOR, BookPart.BINDING);
    }

    @Test
    void shouldTreatALoanWithoutThePersonAsBlank() {
        String text = "Tytuł;Autor;Egzemplarz;Osoba\nDiuna;Frank Herbert;Pożyczona komuś;\n";

        assertThat(blankPartsOf(text)).contains(BookPart.COPY, BookPart.COPY_SINCE);
    }

    @Test
    void shouldTellThatOnlyThePlaceInTheSeriesIsBlank() {
        assertThat(blankPartsOf("Tytuł;Autor;Seria\nDiuna;Frank Herbert;Kroniki Diuny\n"))
                .contains(BookPart.PLACE_IN_SERIES)
                .doesNotContain(BookPart.SERIES);
        assertThat(blankPartsOf("Tytuł;Autor;Seria\nDiuna;Frank Herbert;Kroniki Diuny 1\n"))
                .doesNotContain(BookPart.PLACE_IN_SERIES, BookPart.SERIES);
    }

    @Test
    void shouldFindNothingElseBlankInTheRowOfAFullUnreadBook() {
        LibraryExport export = new LibraryExport(libraryWithOneFullBook(), TableLanguage.PL);
        ByteArrayOutputStream csv = new ByteArrayOutputStream();
        csvFormat.write(export, csv);

        BackedUpBook fullRow = csvFormat.read(csv.toByteArray()).books().getLast();
        assertThat(fullRow.blankParts()).containsExactly(BookPart.READ_ON);
    }

    private Set<BookPart> blankPartsOf(String text) {
        byte[] file = text.getBytes(StandardCharsets.UTF_8);
        return csvFormat.read(file).books().getFirst().blankParts();
    }

    @Test
    void shouldRefuseASheetWithoutATitleColumn() {
        byte[] file = "Imię;Nazwisko\nJan;Kowalski\n".getBytes(StandardCharsets.UTF_8);

        assertThat(csvFormat.reads(file)).isFalse();
        assertThatThrownBy(() -> csvFormat.read(file))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
        assertThat(csvFormat.format()).isEqualTo(LibraryFileFormat.CSV);
        assertThat(xlsxFormat.format()).isEqualTo(LibraryFileFormat.XLSX);
    }

    private byte[] handMadeSheet() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Workbook workbook = new Workbook(output, "Excel", "1.0");
        Worksheet sheet = workbook.newWorksheet("Arkusz1");
        sheet.value(0, 2, "Tworzone od 11.11.2026");
        List<String> header = List.of(
                "Lp.",
                "Tytuł",
                "Autor",
                "Str.",
                "Seria/Tom",
                "Gatunek",
                "Wydawnictwo",
                "Data wydania",
                "Kolor",
                "Okładka",
                "Język");
        for (int column = 0; column < header.size(); column++) {
            sheet.value(2, column + 1, header.get(column));
        }
        sheet.value(3, 1, 1);
        sheet.value(3, 2, "Zostań, jeśli kochasz");
        sheet.value(3, 3, "Gayle Forman");
        sheet.value(3, 4, 248);
        sheet.value(3, 5, "Jeśli zostanę 1");
        sheet.value(3, 6, "Literatura młodzieżowa");
        sheet.value(3, 7, "Nasza Księgarnia");
        sheet.value(3, 8, 41892);
        sheet.value(3, 9, "Biały");
        sheet.value(3, 10, "Miękka");
        sheet.value(3, 11, "Polski");
        sheet.value(4, 1, 2);
        sheet.value(4, 2, "Więzień Labiryntu ");
        sheet.value(4, 3, "James Dashner");
        sheet.value(4, 8, 40544);
        sheet.value(4, 9, "Żółty, Zielony");
        sheet.value(4, 10, "Twarda");
        sheet.value(4, 11, "Łacina");
        sheet.value(5, 1, 3);
        sheet.value(5, 2, "Zeszyt bez autora");
        sheet.value(5, 4, "brak");
        workbook.finish();
        return output.toByteArray();
    }

    private BackedUpLibrary libraryWithOneFullBook() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Kroniki Diuny"), Set.of());
        Edition edition = new Edition(
                new Isbn("9788375780598"),
                new Publisher("Rebis"),
                new PublicationDate(LocalDate.of(1965, 8, 1)),
                Binding.HARDCOVER,
                new Language("en"),
                new PageCount(600),
                true,
                new Volume(1, 2));
        BookDetails details = new BookDetails(
                Set.of(new Genre("Klasyka"), new Genre("SF")),
                new Description("Opis z \"cudzysłowem\";\nw dwóch liniach"),
                new Rating(5),
                true,
                PaletteColor.RED.color(),
                edition,
                new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 1)));
        BookSnapshot book = new BookSnapshot(
                new BookId(UUID.randomUUID()),
                new Title("Diuna"),
                new Authors(Authorship.NAMED, Set.of(new AuthorName("Frank Herbert"))),
                details,
                null,
                new CopyLentTo(new Person("Ania"), new CopyDate(LocalDate.of(2026, 11, 1), clock)),
                new NotRead(),
                null);
        BookSnapshot plain = new BookSnapshot(
                new BookId(UUID.randomUUID()),
                new Title("Atlas"),
                new Authors(Authorship.COLLECTIVE, Set.of()),
                new BookDetails(
                        Set.of(),
                        null,
                        null,
                        false,
                        new CoverColor("#123456"),
                        new Edition(null, null, null, null, null, null, false, null),
                        null),
                null,
                new CopyOnShelf(),
                new NotRead(),
                null);
        return new BackedUpLibrary(
                List.of(dune),
                List.of(new BackedUpBook(plain, null), new BackedUpBook(book, null)),
                false,
                new ReadingHistory());
    }

    private List<BookSnapshot> booksOf(BackedUpLibrary library) {
        return library.books().stream().map(BackedUpBook::book).toList();
    }

    private List<BookId> idsOf(BackedUpLibrary library) {
        return library.books().stream().map(book -> book.book().id()).toList();
    }
}
