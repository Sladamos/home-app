package com.sladamos.book.infrastructure.scanner;

import com.sladamos.book.application.scanner.ScanRelay;
import com.sladamos.book.application.scanner.ScanSessionOpening;
import com.sladamos.book.application.scanner.ScanSessionRecord;
import com.sladamos.book.application.scanner.ScannerUnavailableException;
import com.sladamos.book.application.scanner.WaitingScans;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "books.scanner.relay", havingValue = "none", matchIfMissing = true)
public class NoScanRelay implements ScanRelay {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public void moveScansToWaiting() {
        throw new ScannerUnavailableException();
    }

    @Override
    public WaitingScans waiting() {
        throw new ScannerUnavailableException();
    }

    @Override
    public void open(ScanSessionOpening scanSessionOpening) {
        throw new ScannerUnavailableException();
    }

    @Override
    public void watch(UUID sessionId) {
        throw new ScannerUnavailableException();
    }

    @Override
    public Optional<ScanSessionRecord> session(UUID sessionId) {
        throw new ScannerUnavailableException();
    }

    @Override
    public Optional<byte[]> cover(UUID sessionId, String isbn) {
        throw new ScannerUnavailableException();
    }

    @Override
    public Optional<byte[]> bookCover(UUID sessionId) {
        throw new ScannerUnavailableException();
    }

    @Override
    public void forgetBookCover(UUID sessionId) {
        throw new ScannerUnavailableException();
    }

    @Override
    public void forgetIsbn(UUID sessionId, String isbn) {
        throw new ScannerUnavailableException();
    }

    @Override
    public void close(UUID sessionId) {
        throw new ScannerUnavailableException();
    }

    @Override
    public void closeExpired(Instant now) {}
}
