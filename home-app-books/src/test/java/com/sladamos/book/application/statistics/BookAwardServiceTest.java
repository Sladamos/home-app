package com.sladamos.book.application.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.statistics.AwardChoice;
import com.sladamos.book.domain.statistics.AwardPeriod;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.InMemoryBookAwardRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BookAwardServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemoryReadingStatistics readingStatistics = new InMemoryReadingStatistics();

    private final InMemoryBookAwardRepository bookAwardRepository = readingStatistics.bookAwardRepository();

    private final FinishedBooks finishedBooks = new FinishedBooks(bookRepository, clock);

    private final BookAwardService bookAwardService = readingStatistics.bookAwardService(bookRepository, clock);

    private Optional<BookAward> awardOf(String period) {
        return bookAwardRepository.find(new AwardPeriod(period));
    }

    @Test
    void shouldAwardBestRatedBookOfEndedMonth() {
        Book best = finishedBooks.finished("Diuna", 400, 5, "2026-11-03");
        finishedBooks.finished("Solaris", 200, 3, "2026-11-20");

        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2026-11"))
                .get()
                .satisfies(award -> assertThat(award.book().id()).isEqualTo(best.id()))
                .satisfies(award -> assertThat(award.choice()).isEqualTo(AwardChoice.AUTOMATIC));
    }

    @Test
    void shouldMoveAwardWithBookFinishedInAnotherMonth() {
        Book brisingr = finishedBooks.finished("Brisingr", 700, 5, "2026-06-14");
        Book other = finishedBooks.finished("Eragon", 500, 4, "2026-06-20");
        bookAwardService.settleEndedPeriods();

        brisingr.finishReading(new ReadDate(LocalDate.parse("2026-05-30"), clock));
        bookRepository.save(brisingr);
        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2026-05"))
                .get()
                .satisfies(award -> assertThat(award.book().id()).isEqualTo(brisingr.id()));
        assertThat(awardOf("2026-06"))
                .get()
                .satisfies(award -> assertThat(award.book().id()).isEqualTo(other.id()));
    }

    @Test
    void shouldNotShowAwardOfBookFinishedInAnotherMonthBeforeSettling() {
        Book brisingr = finishedBooks.finished("Brisingr", 700, 5, "2026-06-14");
        finishedBooks.finished("Eragon", 500, 4, "2026-06-20");
        bookAwardService.settleEndedPeriods();

        brisingr.finishReading(new ReadDate(LocalDate.parse("2026-05-30"), clock));
        bookRepository.save(brisingr);
        YearAwardsView awards = readingStatistics
                .readingStatisticsService(bookRepository, clock)
                .statistics(new ReadingStatisticsQuery(Optional.of(Year.of(2026))))
                .awards();

        assertThat(awards.months().get(4).award().title()).isEqualTo("Brisingr");
        assertThat(awards.months().get(5).award().title()).isEqualTo("Eragon");
    }

    @Test
    void shouldKeepAwardOfBookMovedToTrash() {
        Book brisingr = finishedBooks.finished("Brisingr", 700, 5, "2026-06-14");
        bookAwardService.settleEndedPeriods();

        brisingr.moveToTrash(clock.instant());
        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2026-06")).isPresent();
    }

    @Test
    void shouldNotAwardRunningMonth() {
        finishedBooks.finished("Diuna", 400, 5, "2026-12-01");

        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2026-12")).isEmpty();
    }

    @Test
    void shouldLeaveTiedMonthForTheOwner() {
        finishedBooks.finished("Diuna", 400, 5, "2026-10-03");
        finishedBooks.finished("Solaris", 200, 5, "2026-10-20");

        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2026-10")).isEmpty();
    }

    @Test
    void shouldKeepSavedAwardWhenRatingChangesLater() {
        Book first = finishedBooks.finished("Diuna", 400, 5, "2026-11-03");
        Book second = finishedBooks.finished("Solaris", 200, 3, "2026-11-20");
        bookAwardService.settleEndedPeriods();

        first.rate(new Rating(1));
        second.rate(new Rating(5));
        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2026-11"))
                .get()
                .satisfies(award -> assertThat(award.book().id()).isEqualTo(first.id()));
    }

    @Test
    void shouldLetOwnerChooseAnotherBookOfTheMonth() {
        finishedBooks.finished("Diuna", 400, 5, "2026-11-03");
        Book chosen = finishedBooks.finished("Solaris", 200, 3, "2026-11-20");
        bookAwardService.settleEndedPeriods();

        bookAwardService.chooseMonthBook(new ChooseMonthBookCommand(YearMonth.of(2026, 11), chosen.id()));

        assertThat(awardOf("2026-11"))
                .get()
                .satisfies(award -> assertThat(award.book().id()).isEqualTo(chosen.id()))
                .satisfies(award -> assertThat(award.choice()).isEqualTo(AwardChoice.OWNER));
    }

    @Test
    void shouldRefuseBookNotFinishedInThatMonth() {
        Book other = finishedBooks.finished("Diuna", 400, 5, "2026-10-03");
        YearMonth november = YearMonth.of(2026, 11);

        assertThatThrownBy(() -> bookAwardService.chooseMonthBook(new ChooseMonthBookCommand(november, other.id())))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldAwardYearAmongBooksOfItsMonths() {
        finishedBooks.finished("Diuna", 400, 4, "2025-02-03");
        Book best = finishedBooks.finished("Solaris", 200, 5, "2025-07-20");
        finishedBooks.finished("Lalka", 600, 4, "2025-07-21");

        bookAwardService.settleEndedPeriods();

        assertThat(awardOf("2025"))
                .get()
                .satisfies(award -> assertThat(award.book().id()).isEqualTo(best.id()));
    }

    @Test
    void shouldLetOwnerChooseBookOfTheYear() {
        Book chosen = finishedBooks.finished("Diuna", 400, 2, "2026-03-03");

        bookAwardService.chooseYearBook(new ChooseYearBookCommand(Year.of(2026), chosen.id()));

        assertThat(awardOf("2026")).get().satisfies(award -> assertThat(award.choice())
                .isEqualTo(AwardChoice.OWNER));
    }
}
