package com.sladamos.book.application.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.query.BookQueries;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ScanSessionServiceTest {

    private static final Instant NOON = Instant.parse("2026-12-05T12:00:00Z");

    private final UUID sessionId = UUID.fromString("3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60");

    private final InMemoryScanRelay scanRelay = new InMemoryScanRelay();

    private final ScanSecrets scanSecrets = new ScanSecrets();

    private ScanSessionService serviceAt(Instant now) {
        BookQueries bookQueries = new ShelvedIsbnBookQueries(Set.of("9791032305690"));
        return new ScanSessionService(
                scanRelay, new TextPairingCodePicture(), bookQueries, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void shouldShowAPairingCodeWithTheRelayAndTheSecretWhoseHashIsStored() {
        StartedScanSession started = serviceAt(NOON).start(new StartScanSessionCommand(sessionId));

        String pairingCode = new String(started.pairingCodePng(), StandardCharsets.UTF_8);
        assertThat(pairingCode)
                .startsWith("homeapp-scan:1?url=https%3A%2F%2Fabc.supabase.co&key=sb_publishable_test&session="
                        + sessionId + "&secret=");
        String secret = pairingCode.substring(pairingCode.indexOf("&secret=") + "&secret=".length());
        assertThat(scanRelay.opening(sessionId))
                .map(ScanSessionOpening::secretHash)
                .contains(scanSecrets.hashOf(secret));
        assertThat(started.expiresAt()).isEqualTo(NOON.plus(Duration.ofHours(1)));
    }

    @Test
    void shouldGiveEverySessionADifferentSecret() {
        String first = new String(
                serviceAt(NOON).start(new StartScanSessionCommand(sessionId)).pairingCodePng(), StandardCharsets.UTF_8);
        String second = new String(
                serviceAt(NOON).start(new StartScanSessionCommand(sessionId)).pairingCodePng(), StandardCharsets.UTF_8);

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void shouldListScannedBooksAndKeepThemWhenTheCodeIsRenewedAfterExpiry() {
        serviceAt(NOON).start(new StartScanSessionCommand(sessionId));
        scanRelay.scan(sessionId, "9788328708051");
        Instant later = NOON.plus(Duration.ofHours(2));

        assertThat(serviceAt(later).session(sessionId).expired()).isTrue();
        serviceAt(later).start(new StartScanSessionCommand(sessionId));

        ScanSessionView renewed = serviceAt(later).session(sessionId);
        assertThat(renewed.expired()).isFalse();
        assertThat(renewed.books()).containsExactly(new ScannedBook("9788328708051", false));
    }

    @Test
    void shouldCloseOtherExpiredSessionsWhenStartingOne() {
        UUID forgotten = UUID.randomUUID();
        serviceAt(NOON).start(new StartScanSessionCommand(forgotten));

        serviceAt(NOON.plus(Duration.ofHours(2))).start(new StartScanSessionCommand(sessionId));

        assertThat(scanRelay.opening(forgotten)).isEmpty();
    }

    @Test
    void shouldForgetAnAddedBookAndEndTheSession() {
        ScanSessionService scanSessionService = serviceAt(NOON);
        scanSessionService.start(new StartScanSessionCommand(sessionId));
        scanRelay.scan(sessionId, "9788328708051");
        scanRelay.scan(sessionId, "9791032305690");

        scanSessionService.forgetIsbn(new ForgetScannedIsbnCommand(sessionId, "9788328708051"));
        assertThat(scanSessionService.session(sessionId).books())
                .containsExactly(new ScannedBook("9791032305690", true));

        scanSessionService.end(new EndScanSessionCommand(sessionId));
        assertThatThrownBy(() -> scanSessionService.session(sessionId))
                .isInstanceOf(ScanSessionNotFoundException.class);
    }
}
