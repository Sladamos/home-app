package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Genre;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReadingStatisticsService {

    private static final int TOP_AUTHORS = 5;

    private static final int HIGHLIGHTS = 5;

    private static final int RECENT_BOOKS = 4;

    private final ReadingLogReader readingLogReader;

    private final YearAwardsReader yearAwardsReader;

    private final ReadingChallengeService readingChallengeService;

    private final AwardRanking awardRanking;

    private final ReadingTimeSettingsService readingTimeSettingsService;

    private final Clock clock;

    public ReadingStatisticsService(
            ReadingLogReader readingLogReader,
            ReadingTimeSettingsService readingTimeSettingsService,
            YearAwardsReader yearAwardsReader,
            ReadingChallengeService readingChallengeService,
            AwardRanking awardRanking,
            Clock clock) {
        this.readingLogReader = readingLogReader;
        this.readingTimeSettingsService = readingTimeSettingsService;
        this.yearAwardsReader = yearAwardsReader;
        this.readingChallengeService = readingChallengeService;
        this.awardRanking = awardRanking;
        this.clock = clock;
    }

    public ReadingStatisticsView statistics(ReadingStatisticsQuery query) {
        ReadingLog log = readingLogReader.read();
        LocalDate today = LocalDate.now(clock);
        Year shownYear = query.year().orElse(Year.from(today));
        List<ReadBook> books = query.year().map(log::in).orElse(log.all());
        long days = query.year().map(year -> daysOf(year, today)).orElseGet(() -> daysSinceStart(log, today));
        ReadingTotals totals = totals(books, days);
        ReadingTotals previous = query.year()
                .filter(year ->
                        log.firstYear().filter(first -> first.isBefore(year)).isPresent())
                .map(year -> year.minusYears(1))
                .map(year -> totals(log.in(year), daysOf(year, today)))
                .orElse(null);
        List<ReadingTimelinePoint> timeline =
                query.year().map(year -> monthTimeline(log, year)).orElseGet(() -> yearTimeline(log, today));
        return new ReadingStatisticsView(
                query.year().map(Year::getValue).orElse(null),
                readingTimeSettingsService.pace(),
                years(log, today),
                totals,
                previous,
                timeline,
                genres(log, books),
                ratings(books),
                authors(books),
                highlights(books),
                recent(books),
                yearAwardsReader.view(log, shownYear),
                readingChallengeService.view(log, shownYear),
                streak(log, today));
    }

    private ReadingTotals totals(List<ReadBook> books, long days) {
        int pages = books.stream().mapToInt(ReadBook::pages).sum();
        long minutes = books.stream().mapToLong(ReadBook::minutes).sum();
        int withoutPages = (int) books.stream().filter(book -> !book.hasPages()).count();
        long perDay = Math.round((double) minutes / Math.max(1, days));
        return new ReadingTotals(books.size(), pages, minutes, perDay, withoutPages);
    }

    private long daysOf(Year year, LocalDate today) {
        return Year.from(today).equals(year) ? today.getDayOfYear() : year.length();
    }

    private long daysSinceStart(ReadingLog log, LocalDate today) {
        LocalDate start = log.firstYear().orElse(Year.from(today)).atDay(1);
        return ChronoUnit.DAYS.between(start, today) + 1;
    }

    private List<Integer> years(ReadingLog log, LocalDate today) {
        Year current = Year.from(today);
        Year first = log.firstYear().filter(year -> year.isBefore(current)).orElse(current);
        return IntStream.rangeClosed(first.getValue(), current.getValue())
                .boxed()
                .toList();
    }

    private List<ReadingTimelinePoint> monthTimeline(ReadingLog log, Year year) {
        return IntStream.rangeClosed(1, 12)
                .mapToObj(year::atMonth)
                .map(month -> point(month.getMonthValue(), log.in(month)))
                .toList();
    }

    private List<ReadingTimelinePoint> yearTimeline(ReadingLog log, LocalDate today) {
        return years(log, today).stream()
                .map(year -> point(year, log.in(Year.of(year))))
                .toList();
    }

    private ReadingTimelinePoint point(int period, List<ReadBook> books) {
        int pages = books.stream().mapToInt(ReadBook::pages).sum();
        long minutes = books.stream().mapToLong(ReadBook::minutes).sum();
        return new ReadingTimelinePoint(period, books.size(), pages, minutes);
    }

    private List<GenreCount> genres(ReadingLog log, List<ReadBook> books) {
        Map<Optional<String>, Long> counts = books.stream()
                .collect(Collectors.groupingBy(book -> log.mainGenreOf(book).map(Genre::value), Collectors.counting()));
        Comparator<Map.Entry<Optional<String>, Long>> withoutGenreLast =
                Comparator.comparing(entry -> entry.getKey().isEmpty());
        Comparator<Map.Entry<Optional<String>, Long>> byBooks = Comparator.comparing(entry -> -entry.getValue());
        Comparator<Map.Entry<Optional<String>, Long>> byName =
                Comparator.comparing(entry -> entry.getKey().orElse(""));
        return counts.entrySet().stream()
                .sorted(withoutGenreLast.thenComparing(byBooks).thenComparing(byName))
                .map(entry -> new GenreCount(
                        entry.getKey().orElse(null), entry.getValue().intValue()))
                .toList();
    }

    private RatingSummary ratings(List<ReadBook> books) {
        List<RatingCount> counts = IntStream.iterate(5, stars -> stars >= 1, stars -> stars - 1)
                .mapToObj(stars -> new RatingCount(stars, (int)
                        books.stream().filter(book -> book.rating() == stars).count()))
                .toList();
        List<Integer> rated =
                books.stream().map(ReadBook::rating).filter(stars -> stars > 0).toList();
        BigDecimal average = rated.isEmpty()
                ? null
                : BigDecimal.valueOf(rated.stream().mapToInt(Integer::intValue).sum())
                        .divide(BigDecimal.valueOf(rated.size()), 1, RoundingMode.HALF_UP);
        return new RatingSummary(average, counts);
    }

    private List<AuthorCount> authors(List<ReadBook> books) {
        Map<String, Long> counts = books.stream()
                .flatMap(book -> book.book().authors().names().stream())
                .map(AuthorName::value)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(TOP_AUTHORS)
                .map(entry -> new AuthorCount(entry.getKey(), entry.getValue().intValue()))
                .toList();
    }

    private List<ReadBookView> recent(List<ReadBook> books) {
        Comparator<ReadBook> latestFirst =
                Comparator.comparing(ReadBook::finishedOn).reversed().thenComparing(ReadBook::title);
        return books.stream()
                .sorted(latestFirst)
                .limit(RECENT_BOOKS)
                .map(ReadBook::view)
                .toList();
    }

    private List<ReadBookView> highlights(List<ReadBook> books) {
        Comparator<ReadBook> withCoverFirst =
                Comparator.comparing(book -> book.book().cover().isEmpty());
        return awardRanking.ranked(books).stream()
                .sorted(Comparator.comparingInt(ReadBook::rating).reversed().thenComparing(withCoverFirst))
                .limit(HIGHLIGHTS)
                .map(ReadBook::view)
                .toList();
    }

    private StreakView streak(ReadingLog log, LocalDate today) {
        YearMonth month = YearMonth.from(today);
        if (!log.anyIn(month)) {
            month = month.minusMonths(1);
        }
        int current = 0;
        while (log.anyIn(month)) {
            current++;
            month = month.minusMonths(1);
        }
        List<YearMonth> months =
                log.all().stream().map(ReadBook::month).distinct().sorted().toList();
        int record = 0;
        int run = 0;
        Optional<YearMonth> previous = Optional.empty();
        for (YearMonth readMonth : months) {
            boolean continues = previous.filter(last -> last.plusMonths(1).equals(readMonth))
                    .isPresent();
            run = continues ? run + 1 : 1;
            record = Math.max(record, run);
            previous = Optional.of(readMonth);
        }
        return new StreakView(current, record);
    }
}
