package com.sladamos.book.application.scanner;

import com.sladamos.book.application.query.BookQueries;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ScanSessionService {

    private static final Duration SESSION_LENGTH = Duration.ofHours(1);

    private final ScanRelay scanRelay;

    private final PairingCodePicture pairingCodePicture;

    private final BookQueries bookQueries;

    private final Clock clock;

    private final ScanSecrets scanSecrets = new ScanSecrets();

    private final PairingCodeText pairingCodeText = new PairingCodeText();

    public ScanSessionService(
            ScanRelay scanRelay, PairingCodePicture pairingCodePicture, BookQueries bookQueries, Clock clock) {
        this.scanRelay = scanRelay;
        this.pairingCodePicture = pairingCodePicture;
        this.bookQueries = bookQueries;
        this.clock = clock;
    }

    public ScannerStatus status() {
        return new ScannerStatus(scanRelay.address().isPresent());
    }

    public StartedScanSession start(StartScanSessionCommand command) {
        RelayAddress relayAddress = scanRelay.address().orElseThrow(ScannerUnavailableException::new);
        Instant now = clock.instant();
        ScanSecret scanSecret = scanSecrets.newSecret();
        Instant expiresAt = now.plus(SESSION_LENGTH);
        scanRelay.open(new ScanSessionOpening(command.sessionId(), scanSecret.hash(), expiresAt));
        scanRelay.closeExpired(now);
        String pairingCode = pairingCodeText.of(relayAddress, command.sessionId(), scanSecret);
        byte[] pairingCodePng = pairingCodePicture.pngOf(pairingCode);
        return new StartedScanSession(pairingCodePng, expiresAt);
    }

    public ScanSessionView session(UUID sessionId) {
        ScanSessionRecord scanSessionRecord =
                scanRelay.session(sessionId).orElseThrow(() -> new ScanSessionNotFoundException(sessionId));
        Set<String> shelvedIsbns = bookQueries.shelvedIsbn13s();
        List<ScannedBook> books = scanSessionRecord.isbns().stream()
                .map(isbn -> new ScannedBook(isbn, shelvedIsbns.contains(isbn)))
                .toList();
        boolean expired = !scanSessionRecord.expiresAt().isAfter(clock.instant());
        return new ScanSessionView(scanSessionRecord.expiresAt(), expired, books);
    }

    public void forgetIsbn(ForgetScannedIsbnCommand command) {
        scanRelay.forgetIsbn(command.sessionId(), command.isbn());
    }

    public void end(EndScanSessionCommand command) {
        scanRelay.close(command.sessionId());
    }

    public void closeExpiredSessions() {
        scanRelay.closeExpired(clock.instant());
    }
}
