package com.sladamos.book.application.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.details.GenreNotFoundException;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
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

        readingTimeSettingsService.changePace(new ChangeReadingPaceCommand(ReadingPace.FAST));
        readingTimeSettingsService.changeFactor(new ChangeReadingFactorCommand(fantasy, new ReadingFactor("2.0")));

        assertThat(readingTimeSettingsService.pace()).isEqualTo(ReadingPace.FAST);
        assertThat(readingTimeSettingsService.estimate().minutes(book)).isEqualTo(600);
    }

    @Test
    void shouldForgetFactorEqualToDefault() {
        GenreId comics = readingStatistics.genreCatalog().add(new Genre("Komiks"));
        readingTimeSettingsService.changeFactor(new ChangeReadingFactorCommand(comics, new ReadingFactor("0.8")));

        readingTimeSettingsService.changeFactor(new ChangeReadingFactorCommand(comics, new ReadingFactor("0.3")));

        assertThat(readingStatistics.readingTimeSettingsRepository().chosenFactors())
                .isEmpty();
    }

    @Test
    void shouldRefuseFactorOfUnknownGenre() {
        GenreId unknown = new GenreId(UUID.randomUUID());
        ChangeReadingFactorCommand command = new ChangeReadingFactorCommand(unknown, new ReadingFactor("0.8"));

        assertThatThrownBy(() -> readingTimeSettingsService.changeFactor(command))
                .isInstanceOf(GenreNotFoundException.class);
    }
}
