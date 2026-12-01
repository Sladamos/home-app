package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.application.ArchivedBook;
import com.sladamos.book.application.BookArchive;
import com.sladamos.book.application.BookArchiveFormat;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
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
        ZipOutputStream zip = new ZipOutputStream(output);
        List<ArchivedBookDocument> documents = archive.books().stream()
                .map(book -> bookArchiveDocumentMapper.toDocument(book.book(), coverFileOf(book)))
                .toList();
        try {
            putEntry(
                    zip,
                    BOOKS_ENTRY,
                    objectMapper.writeValueAsBytes(
                            new BookArchiveDocument(FORMAT_VERSION, archive.createdAt(), documents)));
            for (ArchivedBook book : archive.books()) {
                if (book.cover() != null) {
                    putEntry(zip, coverFileOf(book), book.cover());
                }
            }
            zip.finish();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public BookArchive read(InputStream input) {
        Map<String, byte[]> entries = entriesOf(input);
        BookArchiveDocument document = Optional.ofNullable(entries.get(BOOKS_ENTRY))
                .map(this::parse)
                .filter(parsed -> parsed.formatVersion() == FORMAT_VERSION)
                .orElseThrow(() -> new InvalidValueException("book.backup.format"));
        return new BookArchive(
                document.createdAt(),
                document.books().stream()
                        .map(book -> new ArchivedBook(
                                bookArchiveDocumentMapper.toSnapshot(book),
                                Optional.ofNullable(book.coverFile())
                                        .map(entries::get)
                                        .orElse(null)))
                        .toList());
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

    private void putEntry(ZipOutputStream zip, String name, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content);
        zip.closeEntry();
    }
}
