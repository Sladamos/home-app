package com.sladamos.book.application.lending;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.copy.CopyBorrowedFrom;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyLentTo;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyOnWishlist;
import com.sladamos.book.domain.copy.CopyReturnedToOwner;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.reading.NotRead;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookLendingServiceTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final BookLendingService bookLendingService = new BookLendingService(bookRepository);
    private final Person jan = new Person("Jan");

    private BookId store(CopyState copy) {
        Book book = new Book(
                new BookId(UUID.randomUUID()),
                new InitialBookState(new Title("Diuna"), Set.of(new AuthorName("Frank Herbert")), copy, new NotRead()));
        bookRepository.save(book);
        return book.id();
    }

    private CopyState copyOf(BookId id) {
        return bookRepository.findById(id).orElseThrow().copy();
    }

    @Test
    void shouldLendAndTakeBackBook() {
        BookId id = store(new CopyOnShelf());

        bookLendingService.lend(new LendBook(id, jan, november25));
        assertThat(copyOf(id)).isEqualTo(new CopyLentTo(jan, november25));

        bookLendingService.takeBack(id);
        assertThat(copyOf(id)).isEqualTo(new CopyOnShelf());
    }

    @Test
    void shouldBorrowAndGiveBackBook() {
        BookId id = store(new CopyOnWishlist());
        CopyDate date = new CopyDate(
                LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        bookLendingService.borrow(new BorrowBook(id, jan, november25));
        assertThat(copyOf(id)).isEqualTo(new CopyBorrowedFrom(jan, november25));

        bookLendingService.giveBack(id, date);
        assertThat(copyOf(id)).isEqualTo(new CopyReturnedToOwner(jan, date));
    }

    @Test
    void shouldAcquireWishedBook() {
        BookId id = store(new CopyOnWishlist());

        bookLendingService.acquire(id);

        assertThat(copyOf(id)).isEqualTo(new CopyOnShelf());
    }

    @Test
    void shouldRejectForbiddenTransitionAndMissingBook() {
        BookId id = store(new CopyOnWishlist());

        assertThatThrownBy(() -> bookLendingService.lend(new LendBook(id, jan, november25)))
                .isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> bookLendingService.acquire(new BookId(UUID.randomUUID())))
                .isInstanceOf(BookNotFoundException.class);
    }
}
