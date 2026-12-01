package com.sladamos.book.application.copy;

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

class BookCopyServiceTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final BookCopyService bookCopyService = new BookCopyService(bookRepository);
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

    private void changeCopy(BookId id, CopyState target) {
        bookCopyService.changeCopy(new ChangeBookCopyCommand(id, target));
    }

    @Test
    void shouldLendAndTakeBackBook() {
        BookId id = store(new CopyOnShelf());

        changeCopy(id, new CopyLentTo(jan, november25));
        assertThat(copyOf(id)).isEqualTo(new CopyLentTo(jan, november25));

        changeCopy(id, new CopyOnShelf());
        assertThat(copyOf(id)).isEqualTo(new CopyOnShelf());
    }

    @Test
    void shouldBorrowGiveBackAndAcquireBook() {
        BookId id = store(new CopyOnWishlist());
        CopyDate date = new CopyDate(
                LocalDate.parse("2026-11-28"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        changeCopy(id, new CopyBorrowedFrom(jan, november25));
        assertThat(copyOf(id)).isEqualTo(new CopyBorrowedFrom(jan, november25));

        changeCopy(id, new CopyReturnedToOwner(jan, date));
        assertThat(copyOf(id)).isEqualTo(new CopyReturnedToOwner(jan, date));

        changeCopy(id, new CopyOnShelf());
        assertThat(copyOf(id)).isEqualTo(new CopyOnShelf());
    }

    @Test
    void shouldChangeNothingWhenCopyIsAlreadyInTargetState() {
        BookId id = store(new CopyOnShelf());
        changeCopy(id, new CopyLentTo(jan, november25));

        changeCopy(id, new CopyLentTo(jan, november25));

        assertThat(copyOf(id)).isEqualTo(new CopyLentTo(jan, november25));
    }

    @Test
    void shouldRejectUnreachableStateAndMissingBook() {
        BookId id = store(new CopyOnShelf());
        BookId lent = store(new CopyLentTo(jan, november25));

        assertThatThrownBy(() -> changeCopy(id, new CopyOnWishlist()))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.wishlist.notReachable");
        assertThatThrownBy(() -> changeCopy(lent, new CopyLentTo(new Person("Ola"), november25)))
                .isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> changeCopy(new BookId(UUID.randomUUID()), new CopyOnShelf()))
                .isInstanceOf(BookNotFoundException.class);
    }
}
