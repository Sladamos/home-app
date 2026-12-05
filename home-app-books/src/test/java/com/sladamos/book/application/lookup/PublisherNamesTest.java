package com.sladamos.book.application.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PublisherNamesTest {

    private final PublisherNames publisherNames = new PublisherNames();

    @Test
    void shouldDropTheWordPublishingHouseInFrontOfAName() {
        assertThat(publisherNames.shortened("Wydawnictwo Galeria Książki")).isEqualTo("Galeria Książki");
        assertThat(publisherNames.shortened("Wydawnictwo Rebis")).isEqualTo("Rebis");
        assertThat(publisherNames.shortened("wydawnictwo Znak")).isEqualTo("Znak");
        assertThat(publisherNames.shortened("Wyd. Amber")).isEqualTo("Amber");
        assertThat(publisherNames.shortened("Wydawnictwo \"Papierowy Księżyc\""))
                .isEqualTo("Papierowy Księżyc");
    }

    @Test
    void shouldKeepTheWordWhenItBelongsToTheName() {
        assertThat(publisherNames.shortened("Wydawnictwo Literackie")).isEqualTo("Wydawnictwo Literackie");
        assertThat(publisherNames.shortened("Wydawnictwo Czarne")).isEqualTo("Wydawnictwo Czarne");
        assertThat(publisherNames.shortened("Wydawnictwo Naukowe PWN")).isEqualTo("Wydawnictwo Naukowe PWN");
        assertThat(publisherNames.shortened("Wydawnictwo Kobiece")).isEqualTo("Wydawnictwo Kobiece");
    }

    @Test
    void shouldLeaveOtherNamesAlone() {
        assertThat(publisherNames.shortened("Świat Książki")).isEqualTo("Świat Książki");
        assertThat(publisherNames.shortened("Wydawnictwo")).isEqualTo("Wydawnictwo");
    }
}
