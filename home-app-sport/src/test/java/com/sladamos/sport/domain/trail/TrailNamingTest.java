package com.sladamos.sport.domain.trail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class TrailNamingTest {

    @Test
    void stripsTheNameAndTheNote() {
        TrailNaming naming = new TrailNaming("  Giewont ", " ładnie ");

        assertThat(naming.name()).isEqualTo("Giewont");
        assertThat(naming.note()).isEqualTo("ładnie");
    }

    @Test
    void needsANameOfAtMost100Characters() {
        assertThat(new TrailNaming("g".repeat(100), null).note()).isEmpty();
        assertThatThrownBy(() -> new TrailNaming("g".repeat(101), "")).hasMessage("sport.validation.trailName");
        assertThatThrownBy(() -> new TrailNaming("   ", "")).hasMessage("sport.validation.trailName");
        assertThatThrownBy(() -> new TrailNaming("Giewont", "n".repeat(1001))).hasMessage("sport.validation.trailNote");
    }

    @Test
    void takesADurationFromASecondToTwoWeeks() {
        assertThat(new TrailDuration(Optional.of(1)).seconds()).contains(1);
        assertThat(new TrailDuration(Optional.of(1_209_600)).seconds()).contains(1_209_600);
        assertThat(new TrailDuration(null).seconds()).isEmpty();
        assertThatThrownBy(() -> new TrailDuration(Optional.of(0))).hasMessage("sport.validation.trailDuration");
        assertThatThrownBy(() -> new TrailDuration(Optional.of(1_209_601)))
                .hasMessage("sport.validation.trailDuration");
    }
}
