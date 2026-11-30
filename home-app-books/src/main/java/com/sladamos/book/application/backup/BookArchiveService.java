package com.sladamos.book.application.backup;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookArchiveService {

    private final BookRepository bookRepository;
    private final CoverStorage coverStorage;
    private final BookArchiveFormat bookArchiveFormat;
    private final Clock clock;

    public BookArchiveService(
            BookRepository bookRepository,
            CoverStorage coverStorage,
            BookArchiveFormat bookArchiveFormat,
            Clock clock) {
        this.bookRepository = bookRepository;
        this.coverStorage = coverStorage;
        this.bookArchiveFormat = bookArchiveFormat;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public void export(OutputStream output) {
        List<Book> library = bookRepository.all();
        List<ArchivedBook> books = library.stream().map(this::archived).toList();
        Instant createdAt = clock.instant();
        BookArchive archive = new BookArchive(createdAt, books);
        bookArchiveFormat.write(archive, output);
    }

    public int restore(InputStream input) {
        BookArchive archive = bookArchiveFormat.read(input);
        List<ArchivedBook> books = archive.books();
        books.forEach(this::restore);
        return books.size();
    }

    private ArchivedBook archived(Book book) {
        BookSnapshot snapshot = book.snapshot();
        byte[] cover = book.cover()
                .flatMap(coverId -> coverStorage.load(coverId, CoverVariant.FULL))
                .orElse(null);
        return new ArchivedBook(snapshot, cover);
    }

    private void restore(ArchivedBook archived) {
        BookSnapshot snapshot = archived.book();
        Optional<Book> existing = bookRepository.findById(snapshot.id());
        existing.flatMap(Book::cover).ifPresent(coverStorage::remove);
        CoverId cover =
                Optional.ofNullable(archived.cover()).map(coverStorage::store).orElse(null);
        BookSnapshot restoredState = snapshot.withCover(cover);
        Book restored = new Book(restoredState);
        bookRepository.save(restored);
    }
}
