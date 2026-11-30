package com.sladamos.book.application.backup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BookArchiveServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();

    private final RememberingArchiveFormat archiveFormat = new RememberingArchiveFormat();

    private final BookArchiveService bookArchiveService =
            new BookArchiveService(bookRepository, coverStorage, archiveFormat, clock);

    private static class RememberingArchiveFormat implements BookArchiveFormat {

        private BookArchive archive;

        @Override
        public void write(BookArchive archive, OutputStream output) {
            this.archive = archive;
        }

        @Override
        public BookArchive read(InputStream input) {
            return archive;
        }
    }

    private Book storedBook(String title) {
        Book book = new Book(bookRepository.nextId(), new Title(title), Set.of(new AuthorName("Frank Herbert")));
        bookRepository.save(book);
        return book;
    }

    @Test
    void shouldExportEveryBookWithItsFullCover() {
        Book withCover = storedBook("Diuna");
        withCover.changeCover(coverStorage.store(new byte[] {1, 2, 3}));
        Book withoutCover = storedBook("Mesjasz Diuny");

        bookArchiveService.export(new ByteArrayOutputStream());

        assertThat(archiveFormat.archive.createdAt()).isEqualTo(clock.instant());
        assertThat(archiveFormat.archive.books())
                .extracting(ArchivedBook::book)
                .containsExactly(withCover.snapshot(), withoutCover.snapshot());
        assertThat(archiveFormat.archive.books().get(0).cover()).containsExactly(1, 2, 3);
        assertThat(archiveFormat.archive.books().get(1).cover()).isNull();
    }

    @Test
    void shouldRestoreBooksReplacingExistingOnesAndTheirCovers() {
        Book book = storedBook("Diuna");
        book.changeCover(coverStorage.store(new byte[] {1}));
        book.rate(new Rating(5));
        bookArchiveService.export(new ByteArrayOutputStream());
        CoverId currentCover = coverStorage.store(new byte[] {9});
        book.changeCover(currentCover);
        book.retitle(new Title("Zmieniony tytuł"));

        int restored = bookArchiveService.restore(new ByteArrayInputStream(new byte[0]));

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
        bookArchiveService.export(new ByteArrayOutputStream());
        bookRepository.remove(book);

        bookArchiveService.restore(new ByteArrayInputStream(new byte[0]));

        assertThat(bookRepository.findById(book.id())).isPresent();
        assertThat(bookRepository.get(book.id()).cover()).isEmpty();
    }
}
