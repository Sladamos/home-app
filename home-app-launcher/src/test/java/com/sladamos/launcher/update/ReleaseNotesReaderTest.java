package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReleaseNotesReaderTest {

    private final ReleaseNotesReader releaseNotesReader = new ReleaseNotesReader();

    @Test
    void readsTheNotesInTheLanguageOfTheComputer() {
        byte[] changes =
                """
                {"module":"books","version":"2.1.0","changes":[
                  {"pl":"Półkę można przefiltrować po gatunku.","en":"The shelf can be filtered by genre."}
                ]}
                """
                        .getBytes(StandardCharsets.UTF_8);

        ReleaseNotes releaseNotes = releaseNotesReader.read(changes);

        assertThat(releaseNotes.in(Locale.of("pl", "PL"))).containsExactly("Półkę można przefiltrować po gatunku.");
        assertThat(releaseNotes.in(Locale.ENGLISH)).containsExactly("The shelf can be filtered by genre.");
    }

    @Test
    void skipsANoteMissingALanguage() {
        byte[] changes = "{\"changes\":[{\"pl\":\"Tylko polski\"}]}".getBytes(StandardCharsets.UTF_8);

        assertThat(releaseNotesReader.read(changes).isEmpty()).isTrue();
    }

    @Test
    void hasNoNotesForSomethingThatIsNotJson() {
        byte[] changes = "<html>".getBytes(StandardCharsets.UTF_8);

        assertThat(releaseNotesReader.read(changes).isEmpty()).isTrue();
    }

    @Test
    void hasNoNotesWithoutTheFile(@TempDir Path folder) {
        assertThat(releaseNotesReader.readFile(folder.resolve("changes.json")).isEmpty())
                .isTrue();
    }
}
