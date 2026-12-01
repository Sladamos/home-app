package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import com.sladamos.book.domain.reading.ReadingInProgress;
import com.sladamos.book.domain.reading.ReadingState;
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

    private void changeReading(ReadingState target) {
        bookReadingService.changeReading(new ChangeBookReadingCommand(id, target));
    }

    @Test
    void shouldStartFinishAndResetReading() {
        bookRepository.save(
                new Book(id, new InitialBookState(new Title("Diuna"), Set.of(new AuthorName("Frank Herbert")))));
        ReadDate date = new ReadDate(
                LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        changeReading(new ReadingInProgress());
        assertThat(stored().reading().status()).isEqualTo(ReadingStatus.READING);

        changeReading(new ReadingFinished(date));
        changeReading(new ReadingFinished(date));
        assertThat(stored().reading().finishedOn()).contains(date);

        changeReading(new NotRead());
        assertThat(stored().reading().status()).isEqualTo(ReadingStatus.NOT_READ);

        changeReading(new ReadingFinished());
        assertThat(stored().reading().status()).isEqualTo(ReadingStatus.FINISHED);
        assertThat(stored().reading().finishedOn()).isEmpty();
    }
}
