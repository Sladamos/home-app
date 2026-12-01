package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookReadingServiceTest {

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final BookReadingService bookReadingService = new BookReadingService(bookRepository);
    private final BookId id = new BookId(UUID.randomUUID());

    private Book stored() {
        return bookRepository.findById(id).orElseThrow();
    }

    @Test
    void shouldStartFinishAndResetReading() {
        bookRepository.save(
                new Book(id, new InitialBookState(new Title("Diuna"), Set.of(new AuthorName("Frank Herbert")))));
        ReadDate date = new ReadDate(
                LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        bookReadingService.start(id);
        assertThat(stored().reading().status()).isEqualTo(ReadingStatus.READING);

        bookReadingService.finish(id, date);
        assertThat(stored().reading().finishedOn()).contains(date);

        bookReadingService.reset(id);
        assertThat(stored().reading().status()).isEqualTo(ReadingStatus.NOT_READ);
    }
}
