package com.sladamos.book.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.backup.ArchivedBook;
import com.sladamos.book.application.backup.BookArchive;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyReturnedToOwner;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class ZipBookArchiveFormatTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    private final ZipBookArchiveFormat zipBookArchiveFormat =
            new ZipBookArchiveFormat(JsonMapper.builder().build(), new BookArchiveDocumentMapper(clock));

    private BookSnapshot fullBook() {
        return new BookSnapshot(
                new BookId(UUID.randomUUID()),
                new Title("Diuna"),
                Set.of(new AuthorName("Frank Herbert")),
                Set.of(new Genre("Science Fiction"), new Genre("Klasyka")),
                new Isbn("978-0-441-17271-9"),
                new Description("Pustynna planeta"),
                new Publisher("Rebis"),
                new PageCount(600),
                new Rating(5),
                true,
                null,
                new CopyReturnedToOwner(new Person("Jan"), new CopyDate(LocalDate.parse("2026-11-20"), clock)),
                new ReadingFinished(new ReadDate(LocalDate.parse("2026-11-10"), clock)),
                Instant.parse("2026-11-29T08:00:00Z"));
    }

    private BookSnapshot minimalBook() {
        return new BookSnapshot(
                new BookId(UUID.randomUUID()),
                new Title("Mesjasz Diuny"),
                Set.of(new AuthorName("Frank Herbert")),
                Set.of(),
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                new CopyOnShelf(),
                new NotRead(),
                null);
    }

    private byte[] written(BookArchive archive) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        zipBookArchiveFormat.write(archive, output);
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
        BookArchive archive = new BookArchive(
                clock.instant(), List.of(new ArchivedBook(full, new byte[] {1, 2}), new ArchivedBook(minimal, null)));

        BookArchive restored = zipBookArchiveFormat.read(new ByteArrayInputStream(written(archive)));

        assertThat(restored.createdAt()).isEqualTo(clock.instant());
        assertThat(restored.books()).extracting(ArchivedBook::book).containsExactly(full, minimal);
        assertThat(restored.books().get(0).cover()).containsExactly(1, 2);
        assertThat(restored.books().get(1).cover()).isNull();
    }

    @Test
    void shouldWriteVersionedJsonAndCoverFiles() throws IOException {
        BookSnapshot book = fullBook();
        byte[] zip = written(new BookArchive(clock.instant(), List.of(new ArchivedBook(book, new byte[] {7}))));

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

        assertThat(names).containsExactly("books.json", "covers/" + book.id().value() + ".jpg");
        assertThat(json)
                .contains("\"formatVersion\":1")
                .contains("\"isbn\":\"978-0-441-17271-9\"")
                .contains("\"copyStatus\":\"RETURNED_TO_OWNER\"")
                .contains("\"readOn\":\"2026-11-10\"");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"formatVersion\":2,\"books\":[]}",
                "not json",
            })
    void shouldRejectUnknownFormat(String json) throws IOException {
        byte[] zip = zipWith("books.json", json);

        assertThatThrownBy(() -> zipBookArchiveFormat.read(new ByteArrayInputStream(zip)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
    }

    @Test
    void shouldRejectArchiveWithoutBooks() throws IOException {
        byte[] zip = zipWith("other.txt", "hello");

        assertThatThrownBy(() -> zipBookArchiveFormat.read(new ByteArrayInputStream(zip)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
        assertThatThrownBy(() -> zipBookArchiveFormat.read(new ByteArrayInputStream("not a zip".getBytes())))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
    }

    @Test
    void shouldReportBrokenStreams() {
        InputStream brokenInput = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("disk unplugged");
            }
        };
        OutputStream brokenOutput = new OutputStream() {
            @Override
            public void write(int value) throws IOException {
                throw new IOException("disk full");
            }
        };
        BookArchive emptyArchive = new BookArchive(clock.instant(), List.of());

        assertThatThrownBy(() -> zipBookArchiveFormat.read(brokenInput))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.backup.format");
        assertThatThrownBy(() -> zipBookArchiveFormat.write(emptyArchive, brokenOutput))
                .isInstanceOf(UncheckedIOException.class);
    }
}
