package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.lookup.FoundSeries;
import org.junit.jupiter.api.Test;

class SeriesNumberingTest {

    private final SeriesNumbering seriesNumbering = new SeriesNumbering(new VolumeNumbers());

    @Test
    void shouldTakeThePartWrittenInWordsOutOfTheSeriesName() {
        assertThat(seriesNumbering.seriesOf("Dziedzictwa księga trzecia", null))
                .isEqualTo(new FoundSeries("Dziedzictwa", 3));
        assertThat(seriesNumbering.seriesOf("Kroniki Narnii, tom pierwszy", null))
                .isEqualTo(new FoundSeries("Kroniki Narnii", 1));
        assertThat(seriesNumbering.seriesOf("Saga o ludziach lodu. Część dziesiąta", null))
                .isEqualTo(new FoundSeries("Saga o ludziach lodu", 10));
        assertThat(seriesNumbering.seriesOf("Wiedźmin t. II", null)).isEqualTo(new FoundSeries("Wiedźmin", 2));
        assertThat(seriesNumbering.seriesOf("Igrzyska śmierci ; cz. 3", null))
                .isEqualTo(new FoundSeries("Igrzyska śmierci", 3));
    }

    @Test
    void shouldKeepTheNumberTheSourceGaveAndNamesWithoutAPart() {
        assertThat(seriesNumbering.seriesOf("Dziedzictwa księga trzecia", 5))
                .isEqualTo(new FoundSeries("Dziedzictwa", 5));
        assertThat(seriesNumbering.seriesOf("Wielka kolekcja", 2)).isEqualTo(new FoundSeries("Wielka kolekcja", 2));
        assertThat(seriesNumbering.seriesOf("Tomek na tropach Yeti", null))
                .isEqualTo(new FoundSeries("Tomek na tropach Yeti", null));
        assertThat(seriesNumbering.seriesOf("Księga i tom wierszy", null))
                .isEqualTo(new FoundSeries("Księga i tom wierszy", null));
    }
}
