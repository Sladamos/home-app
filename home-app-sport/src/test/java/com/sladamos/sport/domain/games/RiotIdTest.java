package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.lol.RiotId;
import org.junit.jupiter.api.Test;

class RiotIdTest {

    @Test
    void splitsANameAndATag() {
        RiotId riotId = new RiotId("  Sladamos#EUNE ");

        assertThat(riotId.value()).isEqualTo("Sladamos#EUNE");
        assertThat(riotId.gameName()).isEqualTo("Sladamos");
        assertThat(riotId.tagLine()).isEqualTo("EUNE");
    }

    @Test
    void keepsSpacesAndPolishLettersInTheName() {
        RiotId riotId = new RiotId("Pan Kotlet Łódź#2137");

        assertThat(riotId.gameName()).isEqualTo("Pan Kotlet Łódź");
        assertThat(riotId.tagLine()).isEqualTo("2137");
    }

    @Test
    void comparesNamesWithoutCase() {
        assertThat(new RiotId("sladamos#eune").sameAs(new RiotId("Sladamos#EUNE")))
                .isTrue();
        assertThat(new RiotId("Sladamos#EUW").sameAs(new RiotId("Sladamos#EUNE")))
                .isFalse();
    }

    @Test
    void refusesAnIdWithoutATagOrWithOddParts() {
        assertThatThrownBy(() -> new RiotId("Sladamos")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId("#EUNE")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId("Sladamos#")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId("Sla#da#mos")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId("Sladamos#E/../")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId("a".repeat(17) + "#EUNE")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId("Sladamos#TOOLONG")).hasMessage("sport.validation.riotId");
        assertThatThrownBy(() -> new RiotId(null)).hasMessage("sport.validation.riotId");
    }
}
