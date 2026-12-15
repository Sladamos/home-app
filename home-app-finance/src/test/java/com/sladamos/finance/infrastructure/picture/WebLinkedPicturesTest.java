package com.sladamos.finance.infrastructure.picture;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class WebLinkedPicturesTest {

    private final WebLinkedPictures webLinkedPictures =
            new WebLinkedPictures(new FinancePictureProperties(Duration.ofSeconds(2), false));

    @Test
    void neverAsksAddressesInsideTheHomeNetwork() {
        assertThat(webLinkedPictures.download("http://127.0.0.1:1/logo.png")).isEmpty();
        assertThat(webLinkedPictures.download("http://localhost/logo.png")).isEmpty();
        assertThat(webLinkedPictures.download("http://192.168.1.1/logo.png")).isEmpty();
        assertThat(webLinkedPictures.download("http://10.0.0.1/logo.png")).isEmpty();
        assertThat(webLinkedPictures.download("http://[::1]/logo.png")).isEmpty();
    }
}
