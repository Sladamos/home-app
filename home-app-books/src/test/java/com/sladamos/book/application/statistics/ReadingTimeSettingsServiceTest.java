package com.sladamos.book.application.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReadingTimeSettingsServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryReadingStatistics readingStatistics = new InMemoryReadingStatistics();

    private final FinishedBooks finishedBooks = new FinishedBooks(new InMemoryBookRepository(), clock);

    private final ReadingTimeSettingsService readingTimeSettingsService =
            readingStatistics.readingTimeSettingsService();

    @Test
    void shouldEstimatePagesTimesAveragePace() {
        Book novel = finishedBooks.unread("Diuna", 400, "Powieść");

        long minutes = readingTimeSettingsService.estimate().minutes(novel);

        assertThat(minutes).isEqualTo(600);
    }

    @Test
    void shouldReadComicsFasterByDefault() {
        Book comic = finishedBooks.unread("Thorgal", 100, "Komiks");

        long minutes = readingTimeSettingsService.estimate().minutes(comic);

        assertThat(minutes).isEqualTo(45);
    }

    @Test
    void shouldReadScienceFictionLikeANovel() {
        Book book = finishedBooks.unread("Hyperion", 100, "Science Fiction");

        long minutes = readingTimeSettingsService.estimate().minutes(book);

        assertThat(minutes).isEqualTo(150);
    }

    @Test
    void shouldAverageTheFactorsOfAllGenresOfTheBook() {
        Book book = finishedBooks.unread("Kroniki", 100, "Komiks", "Reportaż");

        long minutes = readingTimeSettingsService.estimate().minutes(book);

        assertThat(minutes).isEqualTo(120);
    }

    @Test
    void shouldUseChosenPaceAndGenreFactor() {
        GenreId fantasy = readingStatistics.genreCatalog().add(new Genre("Fantastyka"));
        Book book = finishedBooks.unread("Wiedźmin", 300, "Fantastyka");

        readingTimeSettingsService.change(
                new ChangeReadingTimeCommand(ReadingPace.FAST, Map.of(fantasy, new ReadingFactor("2.0"))));

        assertThat(readingTimeSettingsService.estimate().minutes(book)).isEqualTo(600);
    }

    @Test
    void shouldListEveryGenreWithItsFactorAndDefault() {
        GenreId comics = readingStatistics.genreCatalog().add(new Genre("Komiks"));
        readingStatistics.genreCatalog().add(new Genre("Fantastyka"));

        readingTimeSettingsService.change(
                new ChangeReadingTimeCommand(ReadingPace.SLOW, Map.of(comics, new ReadingFactor("0.8"))));

        ReadingTimeSettingsView settings = readingTimeSettingsService.settings();
        assertThat(settings.pace()).isEqualTo(ReadingPace.SLOW);
        assertThat(settings.genres())
                .extracting(
                        GenreReadingFactorView::name,
                        GenreReadingFactorView::factor,
                        GenreReadingFactorView::defaultFactor)
                .containsExactly(
                        tuple("Komiks", new BigDecimal("0.8"), new BigDecimal("0.3")),
                        tuple("Fantastyka", new BigDecimal("1.0"), new BigDecimal("1.0")));
    }

    @Test
    void shouldForgetFactorLeftOutOrEqualToDefault() {
        GenreId comics = readingStatistics.genreCatalog().add(new Genre("Komiks"));
        readingTimeSettingsService.change(
                new ChangeReadingTimeCommand(ReadingPace.AVERAGE, Map.of(comics, new ReadingFactor("0.8"))));

        readingTimeSettingsService.change(
                new ChangeReadingTimeCommand(ReadingPace.AVERAGE, Map.of(comics, new ReadingFactor("0.3"))));

        assertThat(readingStatistics.readingTimeSettingsRepository().chosenFactors())
                .isEmpty();
    }
}
