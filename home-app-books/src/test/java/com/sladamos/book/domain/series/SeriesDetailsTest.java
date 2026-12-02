package com.sladamos.book.domain.series;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SeriesDetailsTest {

    @ParameterizedTest
    @CsvSource({"0,2", "3,2", "1,0", "1,100"})
    void shouldRejectVolumeOutsideItsCount(int number, int count) {
        assertThatThrownBy(() -> new Volume(number, count))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.volume");
    }

    @Test
    void shouldAcceptLastVolume() {
        assertThat(new Volume(2, 2).number()).isEqualTo(2);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankSeriesName(String name) {
        assertThatThrownBy(() -> new SeriesName(name))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.seriesName");
    }

    @Test
    void shouldRejectTooLongSeriesName() {
        String tooLong = "x".repeat(SeriesName.MAX_LENGTH + 1);

        assertThatThrownBy(() -> new SeriesName(tooLong)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldCompareSeriesNamesByKey() {
        SeriesName name = new SeriesName("  Saga   o Wiedźminie ");

        assertThat(name.value()).isEqualTo("Saga   o Wiedźminie");
        assertThat(name.key()).isEqualTo(new SeriesName("saga o wiedźminie").key());
    }

    @Test
    void shouldRenameSeriesAndReplaceItsMainGenres() {
        Series series =
                new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Wiedźmin"), Set.of(new Genre("Fantasy")));

        series.rename(new SeriesName("Saga o wiedźminie"));
        series.changeMainGenres(Set.of(new Genre("Dark fantasy")));

        assertThat(series.name()).isEqualTo(new SeriesName("Saga o wiedźminie"));
        assertThat(series.mainGenres()).containsExactly(new Genre("Dark fantasy"));
        assertThatThrownBy(() -> series.rename(null)).isInstanceOf(InvalidValueException.class);
    }
}
