package com.sladamos.book.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.backup.BackedUpBook;
import com.sladamos.book.application.backup.BackedUpLibrary;
import com.sladamos.book.application.backup.LibraryExport;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.ReadingHistory;
import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyReturnedToOwner;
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
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import com.sladamos.book.domain.statistics.AwardChoice;
import com.sladamos.book.domain.statistics.AwardPeriod;
import com.sladamos.book.domain.statistics.AwardedBook;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.ReadingChallenge;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class ZipBackupFormatTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    private final ZipBackupFormat zipBackupFormat = new ZipBackupFormat(
            JsonMapper.builder().build(),
            new BackedUpBookDocumentMapper(clock),
            new ZipEntryNames(),
            new ReadingHistoryDocumentMapper(),
            clock);

    private BookSnapshot fullBook() {
        return new BookSnapshot(
                new BookId(UUID.randomUUID()),
                new Title("Diuna"),
                new Authors(Set.of(new AuthorName("Frank Herbert"))),
                new BookDetails(
                        Set.of(new Genre("Science Fiction"), new Genre("Klasyka")),
                        new Description("Pustynna planeta"),
                        new Rating(5),
                        true,
                        PaletteColor.DARK_GREEN.color(),
                        new Edition(
                                new Isbn("978-0-441-17271-9"),
                                new Publisher("Rebis"),
                                new PublicationDate(LocalDate.parse("2007-03-14")),
                                Binding.PAPERBACK,
                                new Language("pl"),
                                new PageCount(600),
                                true,
                                null),
                        null),
                null,
                new CopyReturnedToOwner(new Person("Jan"), new CopyDate(LocalDate.parse("2026-11-20"), clock)),
                new ReadingFinished(new ReadDate(LocalDate.parse("2026-11-10"), clock)),
                Instant.parse("2026-11-29T08:00:00Z"));
    }

    private BookSnapshot minimalBook() {
        return new BookSnapshot(
                new BookId(UUID.randomUUID()),
                new Title("Mesjasz Diuny"),
                new Authors(Authorship.COLLECTIVE),
                new BookDetails(Set.of(), null, null, false, CoverColor.DEFAULT, Edition.UNKNOWN, null),
                null,
                new CopyOnShelf(),
                new NotRead(),
                null);
    }

    private byte[] written(List<BackedUpBook> books) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        zipBackupFormat.write(
                new LibraryExport(new BackedUpLibrary(List.of(), books, true, new ReadingHistory()), TableLanguage.EN),
                output);
        return output.toByteArray();
    }

    private byte[] zipWith(String name, String content) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry(name));
            zip.write(content.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return output.toByteArray();
    }

    @Test
    void shouldRestoreWhatWasWritten() {
        BookSnapshot full = fullBook();
        BookSnapshot minimal = minimalBook();
        List<BackedUpBook> books = List.of(new BackedUpBook(full, new byte[] {1, 2}), new BackedUpBook(minimal, null));

        List<BackedUpBook> restored = zipBackupFormat.read(written(books)).books();

        assertThat(restored).extracting(BackedUpBook::book).containsExactly(full, minimal);
        assertThat(restored.get(0).cover()).containsExactly(1, 2);
        assertThat(restored.get(1).cover()).isNull();
    }

    @Test
    void shouldWriteVersionedJsonAndCoverFiles() throws IOException {
        BookSnapshot book = fullBook();
        byte[] zip = written(List.of(new BackedUpBook(book, new byte[] {7})));

        List<String> names = new ArrayList<>();
        String json = null;
        try (ZipInputStream entries = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = entries.getNextEntry(); entry != null; entry = entries.getNextEntry()) {
                names.add(entry.getName());
                if (entry.getName().equals("books.json")) {
                    json = new String(entries.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }

        assertThat(names)
                .containsExactly(
                        "books.json", "reading.json", "covers/" + book.id().value() + ".jpg");
        assertThat(json)
                .contains("\"formatVersion\":4")
                .contains("\"coverColor\":\"#1c4d2e\"")
                .contains("\"publicationDate\":\"2007-03-14\"")
                .contains("\"createdAt\":\"2026-11-30T12:00:00Z\"")
                .contains("\"isbn\":\"978-0-441-17271-9\"")
                .contains("\"copyStatus\":\"RETURNED_TO_OWNER\"")
                .contains("\"readOn\":\"2026-11-10\"");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"formatVersion\":5,\"books\":[]}",
                "not json",
            })
    void shouldRejectUnknownFormat(String json) throws IOException {
        byte[] zip = zipWith("books.json", json);

        assertThatThrownBy(() -> zipBackupFormat.read(zip))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
    }

    @Test
    void shouldReadFirstFormatVersionWithDefaultCoverColor() throws IOException {
        String json =
                """
                {"formatVersion":1,"createdAt":"2026-11-30T12:00:00Z","books":[{
                  "id":"0b6f3c2e-8a52-4a5e-9a51-3f1f6f7f1a01","title":"Lalka","authors":["Bolesław Prus"],
                  "genres":[],"favorite":false,"copyStatus":"ON_SHELF","readingStatus":"NOT_READ"}]}
                """;
        byte[] zip = zipWith("books.json", json);

        List<BackedUpBook> books = zipBackupFormat.read(zip).books();

        assertThat(books).singleElement().satisfies(book -> {
            assertThat(book.book().details().coverColor()).isEqualTo(CoverColor.DEFAULT);
            assertThat(book.book().details().edition()).isEqualTo(Edition.UNKNOWN);
            assertThat(book.book().authors().authorship()).isEqualTo(Authorship.NAMED);
        });
    }

    @Test
    void shouldTranslateHexCoverColorOfVersionTwoToNamedColor() throws IOException {
        String json =
                """
                {"formatVersion":2,"createdAt":"2026-11-30T12:00:00Z","books":[{
                  "id":"0b6f3c2e-8a52-4a5e-9a51-3f1f6f7f1a01","title":"Lalka","authors":["Bolesław Prus"],
                  "genres":[],"favorite":false,"coverColor":"#253A7A","copyStatus":"ON_SHELF",
                  "readingStatus":"NOT_READ"}]}
                """;
        byte[] zip = zipWith("books.json", json);

        List<BackedUpBook> books = zipBackupFormat.read(zip).books();

        assertThat(books).singleElement().satisfies(book -> assertThat(
                        book.book().details().coverColor())
                .isEqualTo(new CoverColor("#253a7a")));
    }

    @Test
    void shouldRejectArchiveWithoutBooks() throws IOException {
        byte[] zip = zipWith("other.txt", "hello");

        assertThatThrownBy(() -> zipBackupFormat.read(zip))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
        assertThatThrownBy(() -> zipBackupFormat.read("not a zip".getBytes()))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
    }

    @Test
    void shouldReportBrokenStreams() {
        OutputStream brokenOutput = new OutputStream() {
            @Override
            public void write(int value) throws IOException {
                throw new IOException("disk full");
            }
        };
        BackedUpLibrary noBooks = new BackedUpLibrary(List.of(), List.of(), true, new ReadingHistory());

        assertThatThrownBy(() -> zipBackupFormat.write(new LibraryExport(noBooks, TableLanguage.EN), brokenOutput))
                .isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void shouldRestoreReadingHistoryThatWasWritten() {
        ReadingChallenge challenge = new ReadingChallenge(Year.of(2026), 52, 15000);
        AwardedBook dune = new AwardedBook(
                new BookId(UUID.randomUUID()), new Title("Diuna"), "Frank Herbert", new CoverColor("#123456"));
        BookAward award = new BookAward(new AwardPeriod("2026-11"), dune, AwardChoice.OWNER);
        ReadingHistory history = new ReadingHistory(
                List.of(challenge),
                List.of(award),
                ReadingPace.FAST,
                Map.of(new Genre("Komiks"), new ReadingFactor("0.4")));
        BackedUpLibrary library = new BackedUpLibrary(List.of(), List.of(), true, history);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        zipBackupFormat.write(new LibraryExport(library, TableLanguage.EN), output);

        BackedUpLibrary restored = zipBackupFormat.read(output.toByteArray());

        assertThat(restored.readingHistory()).isEqualTo(history);
    }

    @Test
    void shouldReadOlderArchiveWithoutReadingHistory() throws IOException {
        String json =
                """
                {"formatVersion":4,"createdAt":"2026-11-30T12:00:00Z","series":[],"books":[]}
                """;
        byte[] zip = zipWith("books.json", json);

        ReadingHistory history = zipBackupFormat.read(zip).readingHistory();

        assertThat(history).isEqualTo(new ReadingHistory());
    }

    @Test
    void shouldRestoreSeriesAndPlacementsThatWereWritten() {
        Series dune = new Series(
                new SeriesId(UUID.randomUUID()), new SeriesName("Kroniki Diuny"), Set.of(new Genre("Science Fiction")));
        SeriesPlacement placement = new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.EXTRA_AFTER_PART, 2));
        BookSnapshot full = fullBook();
        BookSnapshot placed = full.withDetails(full.details().withSeries(placement));
        BackedUpLibrary library =
                new BackedUpLibrary(List.of(dune), List.of(new BackedUpBook(placed, null)), true, new ReadingHistory());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        zipBackupFormat.write(new LibraryExport(library, TableLanguage.EN), output);

        BackedUpLibrary restored = zipBackupFormat.read(output.toByteArray());

        assertThat(restored.series()).singleElement().satisfies(series -> {
            assertThat(series.id()).isEqualTo(dune.id());
            assertThat(series.name()).isEqualTo(dune.name());
            assertThat(series.mainGenres()).isEqualTo(dune.mainGenres());
        });
        assertThat(restored.books()).extracting(BackedUpBook::book).containsExactly(placed);
    }

    @Test
    void shouldReadOnlyAZipWithABooksEntry() {
        byte[] backup = written(List.of());

        assertThat(zipBackupFormat.reads(backup)).isTrue();
        assertThat(zipBackupFormat.reads("Tytuł;Autor".getBytes(StandardCharsets.UTF_8)))
                .isFalse();
        assertThat(zipBackupFormat.format()).isEqualTo(LibraryFileFormat.ZIP);
    }
}
