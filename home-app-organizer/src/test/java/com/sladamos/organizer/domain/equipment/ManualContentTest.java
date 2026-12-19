package com.sladamos.organizer.domain.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ManualContentTest {

    @Test
    void acceptsAPdfAlsoWithSomethingBeforeItsHeader() {
        byte[] plain = "%PDF-1.7 a".getBytes(StandardCharsets.US_ASCII);
        byte[] prefixed = "\r\n%PDF-1.7 a".getBytes(StandardCharsets.US_ASCII);

        assertThat(new ManualContent(plain).bytes()).isEqualTo(plain);
        assertThat(new ManualContent(prefixed).bytes()).isEqualTo(prefixed);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "%PDF", "<html>"})
    void refusesOtherFiles(String content) {
        assertThatThrownBy(() -> new ManualContent(content.getBytes(StandardCharsets.US_ASCII)))
                .hasMessage("organizer.validation.manualKind");
    }

    @Test
    void refusesAFileThatIsTooBig() {
        byte[] content = new byte[ManualContent.MAX_BYTES + 1];

        assertThatThrownBy(() -> new ManualContent(content)).hasMessage("organizer.validation.manualSize");
    }
}
