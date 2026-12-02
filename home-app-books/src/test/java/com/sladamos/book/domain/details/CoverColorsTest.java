package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoverColorsTest {

    @Test
    void shouldKeepOrderWithFirstColorAsMain() {
        CoverColors colors = new CoverColors(List.of(CoverColor.BLACK, CoverColor.DARK_BLUE));

        assertThat(colors.main()).isEqualTo(CoverColor.BLACK);
        assertThat(colors.colors()).containsExactly(CoverColor.BLACK, CoverColor.DARK_BLUE);
    }

    @Test
    void shouldIncludeShadesOfWantedColor() {
        CoverColors colors = new CoverColors(List.of(CoverColor.BLACK, CoverColor.DARK_BLUE));

        assertThat(colors.include(CoverColor.BLUE)).isTrue();
        assertThat(colors.include(CoverColor.DARK_BLUE)).isTrue();
        assertThat(colors.include(CoverColor.GREEN)).isFalse();
    }

    @Test
    void shouldUsePurpleAsDefault() {
        assertThat(CoverColors.DEFAULT.colors()).containsExactly(CoverColor.PURPLE);
    }

    @Test
    void shouldRejectNoColorsTooManyColorsRepeatedColorsAndMissingColor() {
        List<CoverColor> withMissing = new ArrayList<>(Collections.singletonList(null));
        List<List<CoverColor>> wrongColors = List.of(
                List.of(),
                List.of(CoverColor.RED, CoverColor.RED),
                List.of(
                        CoverColor.BLACK,
                        CoverColor.WHITE,
                        CoverColor.RED,
                        CoverColor.BLUE,
                        CoverColor.GOLD,
                        CoverColor.PINK),
                withMissing);

        for (List<CoverColor> colors : wrongColors) {
            assertThatThrownBy(() -> new CoverColors(colors))
                    .isInstanceOf(InvalidValueException.class)
                    .hasMessage("book.validation.coverColors");
        }
        assertThatThrownBy(() -> new CoverColors(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.coverColors");
    }
}
