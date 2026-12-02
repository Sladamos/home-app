package com.sladamos.book.application.backup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LibraryBackupServiceTest {

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();

    private final RememberingBackupFormat backupFormat = new RememberingBackupFormat();

    private final LibraryBackupService libraryBackupService =
            new LibraryBackupService(bookRepository, coverStorage, backupFormat);

    private static class RememberingBackupFormat implements BackupFormat {

        private List<BackedUpBook> books;

        @Override
        public void write(List<BackedUpBook> books, OutputStream output) {
            this.books = books;
        }

        @Override
        public List<BackedUpBook> read(InputStream input) {
            return books;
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

        libraryBackupService.export(new ByteArrayOutputStream());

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
        libraryBackupService.export(new ByteArrayOutputStream());
        CoverId currentCover = coverStorage.store(new byte[] {9});
        book.changeCover(currentCover);
        book.retitle(new Title("Zmieniony tytuł"));

        int restored = libraryBackupService.restore(new RestoreLibraryCommand(new ByteArrayInputStream(new byte[0])));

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
        libraryBackupService.export(new ByteArrayOutputStream());
        bookRepository.remove(book);

        libraryBackupService.restore(new RestoreLibraryCommand(new ByteArrayInputStream(new byte[0])));

        assertThat(bookRepository.findById(book.id())).isPresent();
        assertThat(bookRepository.get(book.id()).cover()).isEmpty();
    }
}
