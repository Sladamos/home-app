package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.application.backup.BackedUpBook;
import com.sladamos.book.application.backup.BackedUpLibrary;
import com.sladamos.book.application.backup.BackupFormat;
import com.sladamos.book.application.backup.LibraryExport;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.ReadingHistory;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.series.Series;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class ZipBackupFormat implements BackupFormat {

    public static final int FORMAT_VERSION = 4;

    private static final Set<Integer> READABLE_VERSIONS = Set.of(1, 2, 3, FORMAT_VERSION);

    public static final String BOOKS_ENTRY = "books.json";

    public static final String COVERS_FOLDER = "covers/";

    public static final String READING_ENTRY = "reading.json";

    private final ObjectMapper objectMapper;

    private final BackedUpBookDocumentMapper backedUpBookDocumentMapper;

    private final ZipEntryNames zipEntryNames;

    private final ReadingHistoryDocumentMapper readingHistoryDocumentMapper;

    private final Clock clock;

    public ZipBackupFormat(
            ObjectMapper objectMapper,
            BackedUpBookDocumentMapper backedUpBookDocumentMapper,
            ZipEntryNames zipEntryNames,
            ReadingHistoryDocumentMapper readingHistoryDocumentMapper,
            Clock clock) {
        this.objectMapper = objectMapper;
        this.backedUpBookDocumentMapper = backedUpBookDocumentMapper;
        this.zipEntryNames = zipEntryNames;
        this.readingHistoryDocumentMapper = readingHistoryDocumentMapper;
        this.clock = clock;
    }

    @Override
    public LibraryFileFormat format() {
        return LibraryFileFormat.ZIP;
    }

    @Override
    public boolean reads(byte[] file) {
        return zipEntryNames.containsEntry(file, BOOKS_ENTRY);
    }

    @Override
    public void write(LibraryExport export, OutputStream output) {
        BackedUpLibrary library = export.library();
        List<ArchiveEntry> entries = new ArrayList<>();
        entries.add(booksEntryOf(library));
        entries.add(readingEntryOf(library));
        library.books().stream()
                .filter(book -> book.cover() != null)
                .map(this::coverEntryOf)
                .forEach(entries::add);
        ZipOutputStream zip = new ZipOutputStream(output);
        try {
            for (ArchiveEntry entry : entries) {
                putEntry(zip, entry);
            }
            zip.finish();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public BackedUpLibrary read(byte[] file) {
        Map<String, byte[]> entries = entriesOf(new ByteArrayInputStream(file));
        byte[] json = entries.get(BOOKS_ENTRY);
        BackupDocument document = Optional.ofNullable(json)
                .map(this::parse)
                .filter(parsed -> READABLE_VERSIONS.contains(parsed.formatVersion()))
                .orElseThrow(() -> new InvalidValueException("book.backup.format"));
        List<Series> series = document.series().stream()
                .map(backedUpBookDocumentMapper::toSeries)
                .toList();
        List<BackedUpBook> books = document.books().stream()
                .map(book -> backedUpBookOf(book, entries))
                .toList();
        ReadingHistory readingHistory = Optional.ofNullable(entries.get(READING_ENTRY))
                .map(this::parseReading)
                .map(readingHistoryDocumentMapper::toHistory)
                .orElseGet(ReadingHistory::new);
        return new BackedUpLibrary(series, books, true, readingHistory);
    }

    private ArchiveEntry readingEntryOf(BackedUpLibrary library) {
        ReadingHistoryDocument document = readingHistoryDocumentMapper.toDocument(library.readingHistory());
        byte[] json = objectMapper.writeValueAsBytes(document);
        return new ArchiveEntry(READING_ENTRY, json);
    }

    private ReadingHistoryDocument parseReading(byte[] json) {
        try {
            return objectMapper.readValue(json, ReadingHistoryDocument.class);
        } catch (JacksonException exception) {
            throw new InvalidValueException("book.backup.format");
        }
    }

    private ArchiveEntry booksEntryOf(BackedUpLibrary library) {
        List<BackedUpSeriesDocument> series = library.series().stream()
                .map(backedUpBookDocumentMapper::toDocument)
                .toList();
        List<BackedUpBookDocument> documents =
                library.books().stream().map(this::documentOf).toList();
        Instant createdAt = clock.instant();
        BackupDocument document = new BackupDocument(FORMAT_VERSION, createdAt, series, documents);
        byte[] json = objectMapper.writeValueAsBytes(document);
        return new ArchiveEntry(BOOKS_ENTRY, json);
    }

    private BackedUpBookDocument documentOf(BackedUpBook book) {
        String coverFile = coverFileOf(book);
        return backedUpBookDocumentMapper.toDocument(book.book(), coverFile);
    }

    private ArchiveEntry coverEntryOf(BackedUpBook book) {
        String coverFile = coverFileOf(book);
        return new ArchiveEntry(coverFile, book.cover());
    }

    private BackedUpBook backedUpBookOf(BackedUpBookDocument document, Map<String, byte[]> entries) {
        BookSnapshot snapshot = backedUpBookDocumentMapper.toSnapshot(document);
        byte[] cover =
                Optional.ofNullable(document.coverFile()).map(entries::get).orElse(null);
        return new BackedUpBook(snapshot, cover);
    }

    private String coverFileOf(BackedUpBook book) {
        return Optional.ofNullable(book.cover())
                .map(cover -> COVERS_FOLDER + book.book().id().value() + ".jpg")
                .orElse(null);
    }

    private BackupDocument parse(byte[] json) {
        try {
            return objectMapper.readValue(json, BackupDocument.class);
        } catch (JacksonException exception) {
            throw new InvalidValueException("book.backup.format");
        }
    }

    private Map<String, byte[]> entriesOf(InputStream input) {
        Map<String, byte[]> entries = new HashMap<>();
        try {
            ZipInputStream zip = new ZipInputStream(input);
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                entries.put(entry.getName(), zip.readAllBytes());
            }
        } catch (IOException exception) {
            throw new InvalidValueException("book.backup.format");
        }
        return entries;
    }

    private void putEntry(ZipOutputStream zip, ArchiveEntry entry) throws IOException {
        ZipEntry zipEntry = new ZipEntry(entry.name());
        zip.putNextEntry(zipEntry);
        zip.write(entry.content());
        zip.closeEntry();
    }
}
