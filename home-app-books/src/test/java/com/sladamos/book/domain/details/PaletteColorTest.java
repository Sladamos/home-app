package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PaletteColorTest {

    @ParameterizedTest
    @CsvSource({"DARK_BLUE, BLUE", "DARK_GREEN, GREEN", "LIGHT_GREEN, GREEN", "BLUE, BLUE", "PINK, PINK"})
    void shouldBelongToItsFamily(PaletteColor shade, PaletteColor family) {
        assertThat(shade.family()).isEqualTo(family);
        assertThat(shade.belongsTo(family)).isTrue();
    }

    @Test
    void shouldNotBelongToNeighbourOrToItsOwnShade() {
        assertThat(PaletteColor.BLUE.belongsTo(PaletteColor.DARK_BLUE)).isFalse();
        assertThat(PaletteColor.TURQUOISE.belongsTo(PaletteColor.BLUE)).isFalse();
    }
}
