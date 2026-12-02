package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicationDateTest {

    @Test
    void shouldKnowOnlyYearWhenDayIsUnknown() {
        PublicationDate publication = new PublicationDate(1974);

        assertThat(publication.year()).isEqualTo(1974);
        assertThat(publication.exactDay()).isEmpty();
    }

    @Test
    void shouldTakeYearFromExactDay() {
        PublicationDate publication = new PublicationDate(LocalDate.parse("2014-09-10"));

        assertThat(publication.year()).isEqualTo(2014);
        assertThat(publication.exactDay()).contains(LocalDate.parse("2014-09-10"));
    }

    @Test
    void shouldRejectDayFromAnotherYear() {
        LocalDate day = LocalDate.parse("2014-09-10");

        assertThatThrownBy(() -> new PublicationDate(2015, day))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.publicationDate");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5, 10000})
    void shouldRejectYearOutsideCalendar(int year) {
        assertThatThrownBy(() -> new PublicationDate(year))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.publicationYear");
    }
}
