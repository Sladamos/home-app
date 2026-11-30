package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.AuthorName;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.BookRuleViolationException;
import com.sladamos.book.domain.Copy;
import com.sladamos.book.domain.Person;
import com.sladamos.book.domain.ReturnDate;
import com.sladamos.book.domain.Title;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookLendingServiceTest {

    private final InMemoryBookRepository books = new InMemoryBookRepository();
    private final BookLendingService lending = new BookLendingService(books);
    private final Person jan = new Person("Jan");

    private BookId store(Copy copy) {
        Book book = new Book(
                new BookId(UUID.randomUUID()), new Title("Diuna"), Set.of(new AuthorName("Frank Herbert")), copy);
        books.save(book);
        return book.id();
    }

    private Copy copyOf(BookId id) {
        return books.findById(id).orElseThrow().copy();
    }

    @Test
    void shouldLendAndTakeBackBook() {
        BookId id = store(new Copy.OnShelf());

        lending.lend(id, jan);
        assertThat(copyOf(id)).isEqualTo(new Copy.LentTo(jan));

        lending.takeBack(id);
        assertThat(copyOf(id)).isEqualTo(new Copy.OnShelf());
    }

    @Test
    void shouldBorrowAndGiveBackBook() {
        BookId id = store(new Copy.Wishlist());
        ReturnDate date = new ReturnDate(
                LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        lending.borrow(id, jan);
        assertThat(copyOf(id)).isEqualTo(new Copy.BorrowedFrom(jan));

        lending.giveBack(id, date);
        assertThat(copyOf(id)).isEqualTo(new Copy.ReturnedToOwner(jan, date));
    }

    @Test
    void shouldAcquireWishedBook() {
        BookId id = store(new Copy.Wishlist());

        lending.acquire(id);

        assertThat(copyOf(id)).isEqualTo(new Copy.OnShelf());
    }

    @Test
    void shouldRejectForbiddenTransitionAndMissingBook() {
        BookId id = store(new Copy.Wishlist());

        assertThatThrownBy(() -> lending.lend(id, jan)).isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> lending.acquire(new BookId(UUID.randomUUID())))
                .isInstanceOf(BookNotFoundException.class);
    }
}
