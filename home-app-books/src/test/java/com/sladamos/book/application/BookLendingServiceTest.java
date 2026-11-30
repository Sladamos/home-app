package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.copy.Copy;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.copy.ReturnDate;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookLendingServiceTest {

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final BookLendingService bookLendingService = new BookLendingService(bookRepository);
    private final Person jan = new Person("Jan");

    private BookId store(Copy copy) {
        Book book = new Book(
                new BookId(UUID.randomUUID()), new Title("Diuna"), Set.of(new AuthorName("Frank Herbert")), copy);
        bookRepository.save(book);
        return book.id();
    }

    private Copy copyOf(BookId id) {
        return bookRepository.findById(id).orElseThrow().copy();
    }

    @Test
    void shouldLendAndTakeBackBook() {
        BookId id = store(new Copy.OnShelf());

        bookLendingService.lend(id, jan);
        assertThat(copyOf(id)).isEqualTo(new Copy.LentTo(jan));

        bookLendingService.takeBack(id);
        assertThat(copyOf(id)).isEqualTo(new Copy.OnShelf());
    }

    @Test
    void shouldBorrowAndGiveBackBook() {
        BookId id = store(new Copy.Wishlist());
        ReturnDate date = new ReturnDate(
                LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        bookLendingService.borrow(id, jan);
        assertThat(copyOf(id)).isEqualTo(new Copy.BorrowedFrom(jan));

        bookLendingService.giveBack(id, date);
        assertThat(copyOf(id)).isEqualTo(new Copy.ReturnedToOwner(jan, date));
    }

    @Test
    void shouldAcquireWishedBook() {
        BookId id = store(new Copy.Wishlist());

        bookLendingService.acquire(id);

        assertThat(copyOf(id)).isEqualTo(new Copy.OnShelf());
    }

    @Test
    void shouldRejectForbiddenTransitionAndMissingBook() {
        BookId id = store(new Copy.Wishlist());

        assertThatThrownBy(() -> bookLendingService.lend(id, jan)).isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> bookLendingService.acquire(new BookId(UUID.randomUUID())))
                .isInstanceOf(BookNotFoundException.class);
    }
}
