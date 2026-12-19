package com.sladamos.organizer.domain.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ManualLinkTest {

    @ParameterizedTest
    @CsvSource({
        "https://example.com/a/pralka%20bosch.pdf?x=1, pralka bosch.pdf",
        "https://www.example.com/, www.example.com.pdf",
        "https://example.com, example.com.pdf",
        "https://example.com/download/123, 123.pdf",
        "https://example.com/Instrukcja.PDF, Instrukcja.PDF"
    })
    void namesTheDownloadedFile(String link, String name) {
        assertThat(new ManualLink(link).fileName().value()).isEqualTo(name);
    }

    @Test
    void refusesALinkThatIsTooLong() {
        String link = "https://example.com/" + "a".repeat(ManualLink.MAX_LENGTH);

        assertThatThrownBy(() -> new ManualLink(link)).hasMessage("organizer.validation.manualLink");
    }
}
