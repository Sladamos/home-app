package com.sladamos.book.application.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.statistics.ReadingChallenge;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReadingStatisticsServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();

    private final InMemoryReadingStatistics readingStatistics = new InMemoryReadingStatistics();

    private final FinishedBooks finishedBooks = new FinishedBooks(bookRepository, clock);

    private final ReadingStatisticsService readingStatisticsService =
            readingStatistics.readingStatisticsService(bookRepository, clock);

    private ReadingStatisticsView statisticsOf(int year) {
        return readingStatisticsService.statistics(new ReadingStatisticsQuery(Optional.of(Year.of(year))));
    }

    private ReadingStatisticsView statisticsOfAllYears() {
        return readingStatisticsService.statistics(new ReadingStatisticsQuery(Optional.empty()));
    }

    @Test
    void shouldCountBooksPagesAndTimeOfTheYear() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03", "Powieść");
        finishedBooks.finished("Solaris", 200, 4, "2026-11-20", "Powieść");
        finishedBooks.finished("Lalka", 600, 4, "2025-05-20", "Powieść");
        finishedBooks.unread("Ogniem i mieczem", 700, "Powieść");

        ReadingTotals totals = statisticsOf(2026).totals();

        assertThat(totals.books()).isEqualTo(2);
        assertThat(totals.pages()).isEqualTo(600);
        assertThat(totals.minutes()).isEqualTo(900);
        assertThat(totals.minutesPerDay()).isEqualTo(3);
    }

    @Test
    void shouldListLastFinishedBooksOfTheYear() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        finishedBooks.finished("Solaris", 200, 4, "2026-11-20");
        finishedBooks.finished("Lalka", 600, 4, "2026-05-20");
        finishedBooks.finished("Faraon", 500, 3, "2026-09-01");
        finishedBooks.finished("Potop", 900, 5, "2026-01-10");
        finishedBooks.finished("Kordian", 150, 4, "2025-12-30");

        assertThat(statisticsOf(2026).recent())
                .extracting(ReadBookView::title)
                .containsExactly("Solaris", "Faraon", "Lalka", "Diuna");
    }

    @Test
    void shouldTellVolumesOfOneBookApart() {
        Book first = finishedBooks.finished("Dziedzictwo", 450, 5, "2026-06-03");
        first.changeEdition(new Edition(null, null, null, null, null, new PageCount(450), false, new Volume(1, 2)));

        ReadBookView read = statisticsOf(2026).recent().getFirst();

        assertThat(read.volumeNumber()).isEqualTo(1);
        assertThat(read.volumeCount()).isEqualTo(2);
    }

    @Test
    void shouldCompareWithPreviousYear() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        finishedBooks.finished("Lalka", 600, 4, "2025-05-20");
        finishedBooks.finished("Faraon", 500, 4, "2025-06-20");

        ReadingStatisticsView statistics = statisticsOf(2026);

        assertThat(statistics.previousYear().books()).isEqualTo(2);
        assertThat(statistics.years()).containsExactly(2025, 2026);
    }

    @Test
    void shouldLeaveOutTrashedBooks() {
        Book trashed = finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        trashed.moveToTrash(clock.instant());

        assertThat(statisticsOf(2026).totals().books()).isZero();
    }

    @Test
    void shouldGroupBooksByMonthOfTheYear() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        finishedBooks.finished("Solaris", 200, 4, "2026-02-20");

        ReadingStatisticsView statistics = statisticsOf(2026);

        assertThat(statistics.timeline()).hasSize(12);
        assertThat(statistics.timeline().get(1)).isEqualTo(new ReadingTimelinePoint(2, 2, 600, 900));
    }

    @Test
    void shouldGroupBooksByYearForAllYears() {
        finishedBooks.finished("Diuna", 400, 5, "2024-02-03");
        finishedBooks.finished("Solaris", 200, 4, "2026-02-20");

        ReadingStatisticsView statistics = statisticsOfAllYears();

        assertThat(statistics.year()).isNull();
        assertThat(statistics.timeline())
                .extracting(ReadingTimelinePoint::period, ReadingTimelinePoint::books)
                .containsExactly(tuple(2024, 1), tuple(2025, 0), tuple(2026, 1));
    }

    @Test
    void shouldCountEachBookOnceUnderItsMostReadGenre() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03", "Fantastyka", "Klasyka");
        finishedBooks.finished("Hyperion", 400, 5, "2026-03-03", "Fantastyka");
        finishedBooks.finished("Lalka", 600, 4, "2026-05-20", "Klasyka");
        finishedBooks.finished("Bez gatunku", 100, 4, "2026-05-21");

        ReadingStatisticsView statistics = statisticsOf(2026);

        assertThat(statistics.genres())
                .containsExactly(
                        new GenreCount("Fantastyka", 2), new GenreCount("Klasyka", 1), new GenreCount(null, 1));
    }

    @Test
    void shouldSummariseRatingsAndAuthors() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        finishedBooks.finished("Mesjasz Diuny", 300, 4, "2026-03-03");

        ReadingStatisticsView statistics = statisticsOf(2026);

        assertThat(statistics.ratings().average()).isEqualByComparingTo(new BigDecimal("4.5"));
        assertThat(statistics.ratings().counts()).first().isEqualTo(new RatingCount(5, 1));
        assertThat(statistics.authors()).containsExactly(new AuthorCount("Frank Herbert", 2));
    }

    @Test
    void shouldShowChallengeProgressAndPastChallenges() {
        readingStatistics.readingChallengeRepository().save(new ReadingChallenge(Year.of(2026), 10, null));
        readingStatistics.readingChallengeRepository().save(new ReadingChallenge(Year.of(2025), 2, null));
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        finishedBooks.finished("Lalka", 600, 4, "2025-05-20");

        ChallengeView challenge = statisticsOf(2026).challenge();

        assertThat(challenge.goalBooks()).isEqualTo(10);
        assertThat(challenge.books()).isEqualTo(1);
        assertThat(challenge.running()).isTrue();
        assertThat(challenge.past())
                .containsExactly(
                        new PastChallengeView(2025, 2, 1),
                        new PastChallengeView(2024, null, 0),
                        new PastChallengeView(2023, null, 0));
    }

    @Test
    void shouldCountMonthsInARowWithAFinishedBook() {
        finishedBooks.finished("A", 100, 5, "2026-09-03");
        finishedBooks.finished("B", 100, 5, "2026-10-03");
        finishedBooks.finished("C", 100, 5, "2026-11-03");
        finishedBooks.finished("D", 100, 5, "2025-01-03");
        finishedBooks.finished("E", 100, 5, "2025-02-03");
        finishedBooks.finished("F", 100, 5, "2025-03-03");
        finishedBooks.finished("G", 100, 5, "2025-04-03");

        StreakView streak = statisticsOf(2026).streak();

        assertThat(streak).isEqualTo(new StreakView(3, 4));
    }

    @Test
    void shouldProposeLeaderOfMonthAndMarkTies() {
        finishedBooks.finished("Diuna", 400, 5, "2026-02-03");
        finishedBooks.finished("Solaris", 200, 3, "2026-02-20");
        finishedBooks.finished("Lalka", 600, 4, "2026-03-20");
        finishedBooks.finished("Faraon", 500, 4, "2026-03-21");

        YearAwardsView awards = statisticsOf(2026).awards();

        MonthAwardsView february = awards.months().get(1);
        assertThat(february.award().title()).isEqualTo("Diuna");
        assertThat(february.award().saved()).isFalse();
        assertThat(february.books()).extracting(ReadBookView::title).containsExactly("Diuna", "Solaris");
        MonthAwardsView march = awards.months().get(2);
        assertThat(march.award()).isNull();
        assertThat(march.tie()).isTrue();
    }
}
