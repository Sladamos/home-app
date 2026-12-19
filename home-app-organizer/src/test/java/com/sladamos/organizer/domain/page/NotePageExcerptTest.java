package com.sladamos.organizer.domain.page;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NotePageExcerptTest {

    @Test
    void showsTheTextAroundTheFoundWords() {
        String text = "a".repeat(200) + " Kolejność partycji " + "b".repeat(200);

        String excerpt = new NotePageExcerpt(text, "partycj").value();

        assertThat(excerpt).startsWith("…").endsWith("…").contains("Kolejność partycji");
        assertThat(excerpt.length()).isLessThanOrEqualTo(NotePageExcerpt.MAX_LENGTH + 2);
    }

    @Test
    void showsTheBeginningWhenOnlyTheTitleMatches() {
        assertThat(new NotePageExcerpt("Krótka treść", "tytuł").value()).isEqualTo("Krótka treść");
        assertThat(new NotePageExcerpt("", "tytuł").value()).isEmpty();
    }

    @Test
    void findsWordsRegardlessOfCase() {
        assertThat(new NotePageExcerpt("x".repeat(300) + " ŁAZIENKA", "łazienka").value())
                .endsWith("ŁAZIENKA");
    }
}
