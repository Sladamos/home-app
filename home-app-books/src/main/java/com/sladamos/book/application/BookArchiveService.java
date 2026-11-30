package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Clock;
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
        List<ArchivedBook> books = bookRepository.all().stream()
                .map(book -> new ArchivedBook(
                        book.snapshot(),
                        book.cover()
                                .flatMap(cover -> coverStorage.load(cover, CoverVariant.FULL))
                                .orElse(null)))
                .toList();
        bookArchiveFormat.write(new BookArchive(clock.instant(), books), output);
    }

    public int restore(InputStream input) {
        List<ArchivedBook> books = bookArchiveFormat.read(input).books();
        books.forEach(this::restore);
        return books.size();
    }

    private void restore(ArchivedBook archived) {
        bookRepository.findById(archived.book().id()).flatMap(Book::cover).ifPresent(coverStorage::remove);
        CoverId cover =
                Optional.ofNullable(archived.cover()).map(coverStorage::store).orElse(null);
        bookRepository.save(new Book(archived.book().withCover(cover)));
    }
}
