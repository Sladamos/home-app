package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import org.junit.jupiter.api.Test;

class TaskTitleTest {

    @Test
    void dropsSpacesAround() {
        assertThat(new TaskTitle("  Odebrać paczkę ").value()).isEqualTo("Odebrać paczkę");
    }

    @Test
    void refusesAnEmptyTitle() {
        assertThatThrownBy(() -> new TaskTitle("   ")).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new TaskTitle(null)).isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void acceptsTwoHundredCharactersAndNoMore() {
        assertThat(new TaskTitle("a".repeat(200)).value()).hasSize(200);
        assertThatThrownBy(() -> new TaskTitle("a".repeat(201))).isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void keepsAnEmptyDescriptionAndRefusesAVeryLongOne() {
        assertThat(new TaskDescription(null).value()).isEmpty();
        assertThatThrownBy(() -> new TaskDescription("a".repeat(4001)))
                .isInstanceOf(InvalidOrganizerValueException.class);
    }
}
