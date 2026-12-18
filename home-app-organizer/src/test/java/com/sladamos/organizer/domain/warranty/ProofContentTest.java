package com.sladamos.organizer.domain.warranty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProofContentTest {

    @Test
    void knowsAPhotoAndAPdfByTheirFirstBytes() {
        byte[] photo = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};

        assertThat(new ProofContent(photo).kind()).isEqualTo(ProofKind.JPEG);
        assertThat(new ProofContent("%PDF-1.7".getBytes(StandardCharsets.US_ASCII)).kind())
                .isEqualTo(ProofKind.PDF);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "%PDF", "<html>", "GIF89a"})
    void refusesOtherFiles(String content) {
        assertThatThrownBy(() -> new ProofContent(content.getBytes(StandardCharsets.US_ASCII)))
                .hasMessage("organizer.validation.proofKind");
    }

    @Test
    void refusesAFileThatIsTooBig() {
        byte[] content = new byte[ProofContent.MAX_BYTES + 1];

        assertThatThrownBy(() -> new ProofContent(content)).hasMessage("organizer.validation.proofSize");
    }
}
