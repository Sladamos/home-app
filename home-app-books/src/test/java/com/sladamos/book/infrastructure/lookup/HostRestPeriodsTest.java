package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class HostRestPeriodsTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");

    private static final String HOST = "data.bn.org.pl";

    private final Clock clock = mock(Clock.class);

    private final HostRestPeriods hostRestPeriods = new HostRestPeriods(clock);

    @Test
    void shouldRestAsLongAsTheServiceAsks() {
        when(clock.instant()).thenReturn(NOW, NOW.plusSeconds(179), NOW.plusSeconds(181));

        hostRestPeriods.rest(HOST, Optional.of("180"));

        assertThat(hostRestPeriods.isResting(HOST)).isTrue();
        assertThat(hostRestPeriods.isResting(HOST)).isFalse();
    }

    @Test
    void shouldRestAtLeastAMinuteAndAtMostTenMinutes() {
        when(clock.instant()).thenReturn(NOW, NOW.plusSeconds(59), NOW, NOW.plusSeconds(599), NOW.plusSeconds(601));

        hostRestPeriods.rest(HOST, Optional.of("1"));
        assertThat(hostRestPeriods.isResting(HOST)).isTrue();
        hostRestPeriods.rest(HOST, Optional.of("86400"));
        assertThat(hostRestPeriods.isResting(HOST)).isTrue();
        assertThat(hostRestPeriods.isResting(HOST)).isFalse();
    }

    @Test
    void shouldRestAMinuteWhenTheServiceGivesNoNumber() {
        when(clock.instant()).thenReturn(NOW, NOW.plusSeconds(59), NOW.plusSeconds(61));

        hostRestPeriods.rest(HOST, Optional.of("Wed, 21 Oct 2026 07:28:00 GMT"));

        assertThat(hostRestPeriods.isResting(HOST)).isTrue();
        assertThat(hostRestPeriods.isResting(HOST)).isFalse();
        assertThat(hostRestPeriods.isResting("openlibrary.org")).isFalse();
    }

    @Test
    void shouldStopCallingAServiceThatAskedToSlowDown() throws IOException {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            exchange.getResponseHeaders().add("Retry-After", "120");
            exchange.sendResponseHeaders(429, -1);
            exchange.close();
        });
        server.start();
        try {
            LookupProperties lookupProperties =
                    new LookupProperties("", "", "", "", "", "", "", Duration.ofSeconds(2), Duration.ZERO, true);
            LookupHttpClient lookupHttpClient =
                    new LookupHttpClient(lookupProperties, Clock.systemUTC(), new HostRestPeriods(Clock.systemUTC()));
            URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + "/book");

            assertThatThrownBy(() -> lookupHttpClient.text(uri, "application/json"))
                    .isInstanceOf(LookupFailedException.class);
            assertThatThrownBy(() -> lookupHttpClient.text(uri, "application/json"))
                    .isInstanceOf(LookupFailedException.class)
                    .hasMessageContaining("slow down");
            assertThat(calls).hasValue(1);
        } finally {
            server.stop(0);
        }
    }
}
