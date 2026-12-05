package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ScanRelay {

    Optional<RelayAddress> address();

    void open(ScanSessionOpening scanSessionOpening);

    Optional<ScanSessionRecord> session(UUID sessionId);

    void forgetIsbn(UUID sessionId, String isbn);

    void close(UUID sessionId);

    void closeExpired(Instant now);
}
