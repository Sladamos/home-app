package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.application.backup.ArchivedBook;
import com.sladamos.book.application.backup.BookArchive;
import com.sladamos.book.application.backup.BookArchiveFormat;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class ZipBookArchiveFormat implements BookArchiveFormat {

    public static final int FORMAT_VERSION = 1;

    public static final String BOOKS_ENTRY = "books.json";

    public static final String COVERS_FOLDER = "covers/";

    private final ObjectMapper objectMapper;

    private final BookArchiveDocumentMapper bookArchiveDocumentMapper;

    public ZipBookArchiveFormat(ObjectMapper objectMapper, BookArchiveDocumentMapper bookArchiveDocumentMapper) {
        this.objectMapper = objectMapper;
        this.bookArchiveDocumentMapper = bookArchiveDocumentMapper;
    }

    @Override
    public void write(BookArchive archive, OutputStream output) {
        List<ArchiveEntry> entries = new ArrayList<>();
        entries.add(booksEntryOf(archive));
        archive.books().stream()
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
    public BookArchive read(InputStream input) {
        Map<String, byte[]> entries = entriesOf(input);
        byte[] json = entries.get(BOOKS_ENTRY);
        BookArchiveDocument document = Optional.ofNullable(json)
                .map(this::parse)
                .filter(parsed -> parsed.formatVersion() == FORMAT_VERSION)
                .orElseThrow(() -> new InvalidValueException("book.backup.format"));
        List<ArchivedBook> books = document.books().stream()
                .map(book -> archivedBookOf(book, entries))
                .toList();
        return new BookArchive(document.createdAt(), books);
    }

    private ArchiveEntry booksEntryOf(BookArchive archive) {
        List<ArchivedBookDocument> documents =
                archive.books().stream().map(this::documentOf).toList();
        BookArchiveDocument document = new BookArchiveDocument(FORMAT_VERSION, archive.createdAt(), documents);
        byte[] json = objectMapper.writeValueAsBytes(document);
        return new ArchiveEntry(BOOKS_ENTRY, json);
    }

    private ArchivedBookDocument documentOf(ArchivedBook book) {
        String coverFile = coverFileOf(book);
        return bookArchiveDocumentMapper.toDocument(book.book(), coverFile);
    }

    private ArchiveEntry coverEntryOf(ArchivedBook book) {
        String coverFile = coverFileOf(book);
        return new ArchiveEntry(coverFile, book.cover());
    }

    private ArchivedBook archivedBookOf(ArchivedBookDocument document, Map<String, byte[]> entries) {
        BookSnapshot snapshot = bookArchiveDocumentMapper.toSnapshot(document);
        byte[] cover =
                Optional.ofNullable(document.coverFile()).map(entries::get).orElse(null);
        return new ArchivedBook(snapshot, cover);
    }

    private String coverFileOf(ArchivedBook book) {
        return Optional.ofNullable(book.cover())
                .map(cover -> COVERS_FOLDER + book.book().id().value() + ".jpg")
                .orElse(null);
    }

    private BookArchiveDocument parse(byte[] json) {
        try {
            return objectMapper.readValue(json, BookArchiveDocument.class);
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
