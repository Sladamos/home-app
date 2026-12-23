package com.sladamos.book.application.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KnownSeriesNamesServiceTest {

    private final InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();
    private final KnownSeriesNamesService knownSeriesNamesService = new KnownSeriesNamesService(seriesRepository);

    private void store(String name) {
        seriesRepository.save(new Series(new SeriesId(UUID.randomUUID()), new SeriesName(name), Set.of()));
    }

    @Test
    void shouldUseTheNameOfASeriesInTheLibraryWrittenInAnotherForm() {
        store("Dziedzictwo");
        store("Wiedźmin");

        assertThat(knownSeriesNamesService.named(new FoundSeries("Dziedzictwa", 3)))
                .isEqualTo(new FoundSeries("Dziedzictwo", 3));
        assertThat(knownSeriesNamesService.named(new FoundSeries("wiedźmina", null)))
                .isEqualTo(new FoundSeries("Wiedźmin", null));
    }

    @Test
    void shouldKeepTheFoundNameWhenNoSeriesOrMoreThanOneMatches() {
        store("Kroniki Diuny");
        store("Saga");
        store("Sagi");

        assertThat(knownSeriesNamesService.named(new FoundSeries("Dziedzictwa", 3)))
                .isEqualTo(new FoundSeries("Dziedzictwa", 3));
        assertThat(knownSeriesNamesService.named(new FoundSeries("Sago", 1))).isEqualTo(new FoundSeries("Sago", 1));
    }
}
