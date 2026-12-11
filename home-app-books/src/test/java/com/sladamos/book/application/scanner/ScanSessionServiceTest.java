package com.sladamos.book.application.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.query.AuthorsView;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.CoverLook;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ScanSessionServiceTest {

    private static final Instant NOON = Instant.parse("2026-12-05T12:00:00Z");

    private final UUID sessionId = UUID.fromString("3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60");

    private final InMemoryScanRelay scanRelay = new InMemoryScanRelay();

    private static final String POTOP = "9788308060179";

    private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};

    private final ScanSecrets scanSecrets = new ScanSecrets();

    private final BookSummary potop = bookWithIsbn("Potop", "978-83-08-06017-9");

    private StartScanSessionCommand startOf(UUID id) {
        return new StartScanSessionCommand(id, Optional.empty());
    }

    private BookSummary bookWithIsbn(String title, String isbn) {
        EditionView edition = new EditionView(isbn, null, null, null, null, null, null, false, null, null);
        DetailsView details = new DetailsView(List.of(), null, null, false, "BLACK", edition, null);
        AuthorsView authors = new AuthorsView(Authorship.NAMED, List.of("Henryk Sienkiewicz"));
        CopyView copy = new CopyView(CopyStatus.ON_SHELF, null, null);
        ReadingView reading = new ReadingView(ReadingStatus.NOT_READ, null);
        RecordTimes times = new RecordTimes(NOON, NOON);
        return new BookSummary(UUID.randomUUID(), title, authors, details, copy, reading, UUID.randomUUID(), times);
    }

    private ScanSessionService serviceAt(Instant now) {
        BookQueries bookQueries = new ShelvedIsbnBookQueries(Set.of("9791032305690", POTOP), List.of(potop));
        return new ScanSessionService(
                scanRelay, new TextPairingCodePicture(), bookQueries, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void shouldShowAPairingCodeWithTheRelayAndTheSecretWhoseHashIsStored() {
        StartedScanSession started = serviceAt(NOON).start(startOf(sessionId));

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
        String first = new String(serviceAt(NOON).start(startOf(sessionId)).pairingCodePng(), StandardCharsets.UTF_8);
        String second = new String(serviceAt(NOON).start(startOf(sessionId)).pairingCodePng(), StandardCharsets.UTF_8);

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void shouldListScannedBooksAndKeepThemWhenTheCodeIsRenewedAfterExpiry() {
        serviceAt(NOON).start(startOf(sessionId));
        scanRelay.scan(sessionId, "9788328708051");
        Instant later = NOON.plus(Duration.ofHours(2));

        assertThat(serviceAt(later).session(sessionId).expired()).isTrue();
        serviceAt(later).start(startOf(sessionId));

        ScanSessionView renewed = serviceAt(later).session(sessionId);
        assertThat(renewed.expired()).isFalse();
        assertThat(renewed.books()).containsExactly(new ScannedBook("9788328708051", false, false));
    }

    @Test
    void shouldCloseOtherExpiredSessionsWhenStartingOne() {
        UUID forgotten = UUID.randomUUID();
        serviceAt(NOON).start(startOf(forgotten));

        serviceAt(NOON.plus(Duration.ofHours(2))).start(startOf(sessionId));

        assertThat(scanRelay.opening(forgotten)).isEmpty();
    }

    @Test
    void shouldForgetAnAddedBookAndEndTheSession() {
        ScanSessionService scanSessionService = serviceAt(NOON);
        scanSessionService.start(startOf(sessionId));
        scanRelay.scan(sessionId, "9788328708051");
        scanRelay.scan(sessionId, "9791032305690");

        scanSessionService.forgetIsbn(sessionId, "9788328708051");
        assertThat(scanSessionService.session(sessionId).books())
                .containsExactly(new ScannedBook("9791032305690", true, false));

        scanSessionService.end(sessionId);
        assertThatThrownBy(() -> scanSessionService.session(sessionId))
                .isInstanceOf(ScanSessionNotFoundException.class);
    }

    @Test
    void shouldPutTheTitleOfTheBookInThePairingCodeOfACoverSession() {
        StartScanSessionCommand command = new StartScanSessionCommand(sessionId, Optional.of("Ogniem i mieczem"));

        StartedScanSession started = serviceAt(NOON).start(command);

        assertThat(new String(started.pairingCodePng(), StandardCharsets.UTF_8)).endsWith("&cover=Ogniem+i+mieczem");
    }

    @Test
    void shouldTellWhichScannedBooksCameWithACoverAndWhichCoversAreForBooksInTheLibrary() {
        ScanSessionService scanSessionService = serviceAt(NOON);
        scanSessionService.start(startOf(sessionId));
        scanRelay.scan(sessionId, "9788328708051");
        scanRelay.scanCover(sessionId, "9788328708051", PHOTO);
        scanRelay.scanCover(sessionId, POTOP, PHOTO);
        scanRelay.scanBookCover(sessionId, PHOTO);

        ScanSessionView view = scanSessionService.session(sessionId);

        assertThat(view.books()).containsExactly(new ScannedBook("9788328708051", false, true));
        assertThat(view.covers().forShelvedBooks())
                .containsExactly(
                        new NewCover(POTOP, List.of(new CoveredBook(potop.id(), "Potop", new CoverLook(potop)))));
        assertThat(view.covers().forBook()).isTrue();
        assertThat(scanSessionService.cover(sessionId, POTOP)).contains(PHOTO);
        assertThat(scanSessionService.bookCover(sessionId)).contains(PHOTO);
    }

    @Test
    void shouldForgetACoverWithItsBookAndTheCoverOfTheChosenBook() {
        ScanSessionService scanSessionService = serviceAt(NOON);
        scanSessionService.start(startOf(sessionId));
        scanRelay.scanCover(sessionId, POTOP, PHOTO);
        scanRelay.scanBookCover(sessionId, PHOTO);

        scanSessionService.forgetIsbn(sessionId, POTOP);
        scanSessionService.forgetBookCover(sessionId);

        ScanSessionView view = scanSessionService.session(sessionId);
        assertThat(view.covers().forShelvedBooks()).isEmpty();
        assertThat(view.covers().forBook()).isFalse();
        assertThat(scanSessionService.cover(sessionId, POTOP)).isEmpty();
    }
}
