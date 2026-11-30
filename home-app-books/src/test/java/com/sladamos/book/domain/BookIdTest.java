package com.sladamos.book.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookIdTest {

    @Test
    void shouldWrapUuid() {
        UUID uuid = UUID.randomUUID();

        assertThat(new BookId(uuid).value()).isEqualTo(uuid);
    }

    @Test
    void shouldRejectMissingUuid() {
        assertThatThrownBy(() -> new BookId(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.id");
    }
}
