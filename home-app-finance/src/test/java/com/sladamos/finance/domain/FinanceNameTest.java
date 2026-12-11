package com.sladamos.finance.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class FinanceNameTest {

    @Test
    void trimsTheNameAndComparesItIgnoringCase() {
        FinanceName name = new FinanceName("  Łódzki Bank ");

        assertThat(name.value()).isEqualTo("Łódzki Bank");
        assertThat(name.key()).isEqualTo(new FinanceName("łódzki bank").key());
    }

    @Test
    void acceptsTheLongestName() {
        String longest = "a".repeat(FinanceName.MAX_LENGTH);

        assertThat(new FinanceName(longest).value()).isEqualTo(longest);
        assertThatThrownBy(() -> new FinanceName(longest + "a")).isInstanceOf(InvalidFinanceValueException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void refusesAMissingName(String value) {
        assertThatThrownBy(() -> new FinanceName(value))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.name");
    }
}
