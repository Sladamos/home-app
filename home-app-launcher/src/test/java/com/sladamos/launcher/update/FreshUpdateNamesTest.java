package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class FreshUpdateNamesTest {

    private final FreshUpdateNames freshUpdateNames = new FreshUpdateNames();

    @Test
    void namesEveryUpdatedPartWithItsVersionAndLeavesTheNotesOut() {
        List<FreshUpdate> freshUpdates = List.of(
                new FreshUpdate("HomeApp", new AppVersion(2, 0, 1), List.of("Okno aktualizacji pokazuje listę")),
                new FreshUpdate("Biblioteka", new AppVersion(2, 0, 0), List.of("Podpowiedzi wydawnictwa")));

        String names = freshUpdateNames.namesOf(freshUpdates);

        assertThat(names).isEqualTo("HomeApp 2.0.1, Biblioteka 2.0.0");
    }

    @Test
    void namesNothingWithoutUpdates() {
        assertThat(freshUpdateNames.namesOf(List.of())).isEmpty();
    }
}
