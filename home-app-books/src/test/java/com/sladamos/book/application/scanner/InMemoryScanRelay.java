package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryScanRelay implements ScanRelay {

    private final RelayAddress relayAddress = new RelayAddress("https://abc.supabase.co", "sb_publishable_test");

    private final Map<UUID, ScanSessionOpening> openings = new HashMap<>();

    private final Map<UUID, List<String>> scannedIsbns = new HashMap<>();

    public void scan(UUID sessionId, String isbn) {
        scannedIsbns.computeIfAbsent(sessionId, id -> new ArrayList<>()).add(isbn);
    }

    public Optional<ScanSessionOpening> opening(UUID sessionId) {
        return Optional.ofNullable(openings.get(sessionId));
    }

    @Override
    public Optional<RelayAddress> address() {
        return Optional.of(relayAddress);
    }

    @Override
    public void open(ScanSessionOpening scanSessionOpening) {
        openings.put(scanSessionOpening.sessionId(), scanSessionOpening);
    }

    @Override
    public Optional<ScanSessionRecord> session(UUID sessionId) {
        return opening(sessionId)
                .map(opening -> new ScanSessionRecord(
                        opening.expiresAt(), List.copyOf(scannedIsbns.getOrDefault(sessionId, List.of()))));
    }

    @Override
    public void forgetIsbn(UUID sessionId, String isbn) {
        scannedIsbns.getOrDefault(sessionId, new ArrayList<>()).remove(isbn);
    }

    @Override
    public void close(UUID sessionId) {
        openings.remove(sessionId);
        scannedIsbns.remove(sessionId);
    }

    @Override
    public void closeExpired(Instant now) {
        List<UUID> expired = openings.values().stream()
                .filter(opening -> !opening.expiresAt().isAfter(now))
                .map(ScanSessionOpening::sessionId)
                .toList();
        expired.forEach(this::close);
    }
}
