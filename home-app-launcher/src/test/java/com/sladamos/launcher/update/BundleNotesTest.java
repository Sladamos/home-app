package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class BundleNotesTest {

    private static final AppVersion VERSION = new AppVersion(2, 0, 2);

    private final BundleNotes bundleNotes = new BundleNotes();

    @Test
    void keepsTheNotesOfASinglePartAsTheyAre() {
        FreshUpdate core = new FreshUpdate("HomeApp", VERSION, List.of("Jedno okno aktualizacji."));

        assertThat(bundleNotes.notesOf(List.of(core))).containsExactly("Jedno okno aktualizacji.");
    }

    @Test
    void namesThePartOfEveryNoteWhenSeveralPartsAreUpdated() {
        FreshUpdate core = new FreshUpdate("HomeApp", VERSION, List.of("Jedno okno aktualizacji."));
        FreshUpdate library = new FreshUpdate("Biblioteka", VERSION, List.of("Filtry z Twoich książek.", "Szybsze."));

        assertThat(bundleNotes.notesOf(List.of(core, library)))
                .containsExactly(
                        "HomeApp: Jedno okno aktualizacji.",
                        "Biblioteka: Filtry z Twoich książek.",
                        "Biblioteka: Szybsze.");
    }

    @Test
    void leavesOutPartsWithoutNotes() {
        FreshUpdate core = new FreshUpdate("HomeApp", VERSION, List.of());
        FreshUpdate finance = new FreshUpdate("Finanse", VERSION, List.of("Nowe wykresy."));

        assertThat(bundleNotes.notesOf(List.of(core, finance))).containsExactly("Finanse: Nowe wykresy.");
    }

    @Test
    void givesNoNotesWhenNoPartHasAny() {
        FreshUpdate core = new FreshUpdate("HomeApp", VERSION, List.of());

        assertThat(bundleNotes.notesOf(List.of(core))).isEmpty();
    }
}
