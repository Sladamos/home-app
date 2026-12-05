package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;

class LocalAddressTest {

    private final LocalAddress localAddress = new LocalAddress();

    @Test
    void namesTheAppWithoutAPortOnTheWebPort() {
        URI address = localAddress.of(80);

        assertThat(address).isEqualTo(URI.create("http://homeapp.localhost/"));
    }

    @Test
    void showsAnyOtherPort() {
        URI address = localAddress.of(41810);

        assertThat(address).isEqualTo(URI.create("http://homeapp.localhost:41810/"));
    }
}
