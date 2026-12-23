package com.sladamos.book.application.lookup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.infrastructure.lookup.FileGenreDictionary;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class BookLookupServiceTest {

    private static final Instant START = Instant.parse("2026-12-04T10:00:00Z");

    private static final Isbn ISBN = new Isbn("9788375780598");

    private final Clock clock = mock(Clock.class);

    private final CountingSource answeringSource = new CountingSource(LookupSource.NATIONAL_LIBRARY, true);

    private final CountingSource failingSource = new CountingSource(LookupSource.WIKIDATA, false);

    private BookLookupService serviceAsking(List<BookDataSource> bookDataSources) {
        BoundedWaitService boundedWaitService = new BoundedWaitService(clock);
        CoverFinderService coverFinderService = new CoverFinderService(
                isbn -> Optional.empty(), link -> Optional.empty(), List.of(), boundedWaitService, clock);
        EditionMergerService editionMergerService = new EditionMergerService(
                new GenreTranslationService(new FileGenreDictionary()),
                new KnownSeriesNamesService(new InMemorySeriesRepository()));
        return new BookLookupService(
                bookDataSources, coverFinderService, editionMergerService, boundedWaitService, clock);
    }

    private void lookUpAfter(BookLookupService bookLookupService, Duration passed) {
        when(clock.instant()).thenReturn(START.plus(passed));
        bookLookupService.lookUp(ISBN);
    }

    @Test
    void shouldRememberAnAnswerOfEverySourceForAQuarterOfAnHour() {
        BookLookupService bookLookupService = serviceAsking(List.of(answeringSource));

        lookUpAfter(bookLookupService, Duration.ZERO);
        lookUpAfter(bookLookupService, Duration.ofMinutes(14));
        assertThat(answeringSource.calls()).isEqualTo(1);

        lookUpAfter(bookLookupService, Duration.ofMinutes(15));
        assertThat(answeringSource.calls()).isEqualTo(2);
    }

    @Test
    void shouldAskAgainAfterThreeMinutesWhenASourceFailed() {
        BookLookupService bookLookupService = serviceAsking(List.of(answeringSource, failingSource));

        lookUpAfter(bookLookupService, Duration.ZERO);
        lookUpAfter(bookLookupService, Duration.ofMinutes(2));
        assertThat(failingSource.calls()).isEqualTo(1);

        lookUpAfter(bookLookupService, Duration.ofMinutes(3));
        assertThat(failingSource.calls()).isEqualTo(2);
        assertThat(answeringSource.calls()).isEqualTo(2);
    }

    @Test
    void shouldNotRememberABookNoSourceFound() {
        BookLookupService bookLookupService = serviceAsking(List.of(failingSource));

        lookUpAfter(bookLookupService, Duration.ZERO);
        lookUpAfter(bookLookupService, Duration.ofSeconds(1));

        assertThat(failingSource.calls()).isEqualTo(2);
    }

    private record CountingSource(LookupSource source, boolean answers, AtomicInteger counter)
            implements BookDataSource {

        private CountingSource(LookupSource source, boolean answers) {
            this(source, answers, new AtomicInteger());
        }

        @Override
        public Optional<FoundEdition> find(Isbn isbn) {
            counter.incrementAndGet();
            if (!answers) {
                throw new IllegalStateException("The source does not answer");
            }
            return Optional.of(new FoundEditionBuilder().title("Sezon burz").build());
        }

        private int calls() {
            return counter.get();
        }
    }
}
