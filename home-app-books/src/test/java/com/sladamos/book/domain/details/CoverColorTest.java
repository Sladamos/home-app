package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CoverColorTest {

    @ParameterizedTest
    @CsvSource({"DARK_BLUE, BLUE", "DARK_GREEN, GREEN", "LIGHT_GREEN, GREEN", "BLUE, BLUE", "MULTICOLOR, MULTICOLOR"})
    void shouldBelongToItsFamily(CoverColor shade, CoverColor family) {
        assertThat(shade.family()).isEqualTo(family);
        assertThat(shade.belongsTo(family)).isTrue();
    }

    @Test
    void shouldNotBelongToNeighbourOrToItsOwnShade() {
        assertThat(CoverColor.BLUE.belongsTo(CoverColor.DARK_BLUE)).isFalse();
        assertThat(CoverColor.TURQUOISE.belongsTo(CoverColor.BLUE)).isFalse();
    }
}
