package com.sladamos.finance.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class FinanceIconTest {

    @ParameterizedTest
    @ValueSource(strings = {"bank", "data:image/png;base64,iVBORw0KGgo="})
    void acceptsAListedIconAndAnUploadedPicture(String value) {
        assertThat(new FinanceIcon(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(
            strings = {
                "Bank icon",
                "https://example.org/logo.png",
                "data:image/svg+xml;base64,PHN2Zz4=",
                "data:text/html;base64,PGI+",
                "data:image/png;base64,",
                "data:image/png;base64,\"><script>"
            })
    void refusesAnythingElse(String value) {
        assertThatThrownBy(() -> new FinanceIcon(value))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.icon");
    }

    @Test
    void refusesAPictureThatIsTooBig() {
        String tooBig = "data:image/png;base64," + "A".repeat(FinanceIcon.MAX_LENGTH);

        assertThatThrownBy(() -> new FinanceIcon(tooBig)).isInstanceOf(InvalidFinanceValueException.class);
    }
}
