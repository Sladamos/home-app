package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ReleaseNotesListTest {

    private final ReleaseNotesList releaseNotesList = new ReleaseNotesList(6);

    private List<String> notes(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(number -> "Zmiana " + number)
                .toList();
    }

    @Test
    void putsEveryNoteInItsOwnRowWithTheMarkApart() {
        String html = releaseNotesList.htmlOf(notes(2));

        assertThat(html).containsSubsequence("•", "Zmiana 1", "•", "Zmiana 2");
        assertThat(html.split("<tr")).hasSize(3);
    }

    @Test
    void showsAtMostSixNotesAndCountsTheRest() {
        List<String> fifteen = notes(15);

        String html = releaseNotesList.htmlOf(fifteen);

        assertThat(html).contains("Zmiana 6").doesNotContain("Zmiana 7");
        assertThat(releaseNotesList.hiddenOf(fifteen)).isEqualTo(9);
    }

    @Test
    void hidesNothingWhenTheNotesFit() {
        assertThat(releaseNotesList.hiddenOf(notes(6))).isZero();
        assertThat(releaseNotesList.hiddenOf(List.of())).isZero();
    }

    @Test
    void writesNothingWithoutNotes() {
        assertThat(releaseNotesList.htmlOf(List.of())).isEmpty();
    }

    @Test
    void showsMarkupInANoteAsText() {
        String html = releaseNotesList.htmlOf(List.of("<b>pogrubione</b> & coś"));

        assertThat(html).contains("&lt;b&gt;pogrubione&lt;/b&gt; &amp; coś").doesNotContain("<b>");
    }
}
