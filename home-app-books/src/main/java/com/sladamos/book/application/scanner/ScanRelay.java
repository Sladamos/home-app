package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ScanRelay {

    boolean isAvailable();

    void moveScansToWaiting();

    WaitingScans waiting();

    void open(ScanSessionOpening scanSessionOpening);

    void watch(UUID sessionId);

    Optional<ScanSessionRecord> session(UUID sessionId);

    Optional<byte[]> cover(UUID sessionId, String isbn);

    Optional<byte[]> bookCover(UUID sessionId);

    void forgetIsbn(UUID sessionId, String isbn);

    void forgetBookCover(UUID sessionId);

    void close(UUID sessionId);

    void closeExpired(Instant now);
}
