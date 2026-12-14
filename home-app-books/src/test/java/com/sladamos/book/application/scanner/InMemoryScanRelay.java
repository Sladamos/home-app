package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class InMemoryScanRelay implements ScanRelay {

    private final Map<UUID, ScanSessionOpening> openings = new HashMap<>();

    private final Map<UUID, List<String>> scannedIsbns = new HashMap<>();

    private final Map<UUID, Map<String, byte[]>> scannedCovers = new HashMap<>();

    private final Map<UUID, byte[]> bookCovers = new HashMap<>();

    public void scan(UUID sessionId, String isbn) {
        scannedIsbns.computeIfAbsent(sessionId, id -> new ArrayList<>()).add(isbn);
    }

    public void scanCover(UUID sessionId, String isbn, byte[] photo) {
        scannedCovers.computeIfAbsent(sessionId, id -> new HashMap<>()).put(isbn, photo);
    }

    public void scanBookCover(UUID sessionId, byte[] photo) {
        bookCovers.put(sessionId, photo);
    }

    public Optional<ScanSessionOpening> opening(UUID sessionId) {
        return Optional.ofNullable(openings.get(sessionId));
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void moveScansToWaiting() {
        throw new UnsupportedOperationException();
    }

    @Override
    public WaitingScans waiting() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void open(ScanSessionOpening scanSessionOpening) {
        openings.put(scanSessionOpening.sessionId(), scanSessionOpening);
    }

    @Override
    public void watch(UUID sessionId) {}

    @Override
    public Optional<ScanSessionRecord> session(UUID sessionId) {
        return opening(sessionId).map(opening -> recordOf(sessionId, opening));
    }

    @Override
    public Optional<byte[]> cover(UUID sessionId, String isbn) {
        return Optional.ofNullable(
                scannedCovers.getOrDefault(sessionId, Map.of()).get(isbn));
    }

    @Override
    public Optional<byte[]> bookCover(UUID sessionId) {
        return Optional.ofNullable(bookCovers.get(sessionId));
    }

    @Override
    public void forgetIsbn(UUID sessionId, String isbn) {
        scannedIsbns.getOrDefault(sessionId, new ArrayList<>()).remove(isbn);
        scannedCovers.getOrDefault(sessionId, new HashMap<>()).remove(isbn);
    }

    @Override
    public void forgetBookCover(UUID sessionId) {
        bookCovers.remove(sessionId);
    }

    @Override
    public void close(UUID sessionId) {
        openings.remove(sessionId);
        scannedIsbns.remove(sessionId);
        scannedCovers.remove(sessionId);
        bookCovers.remove(sessionId);
    }

    @Override
    public void closeExpired(Instant now) {
        List<UUID> expired = openings.values().stream()
                .filter(opening -> !opening.expiresAt().isAfter(now))
                .map(ScanSessionOpening::sessionId)
                .toList();
        expired.forEach(this::close);
    }

    private ScanSessionRecord recordOf(UUID sessionId, ScanSessionOpening opening) {
        List<String> isbns = List.copyOf(scannedIsbns.getOrDefault(sessionId, List.of()));
        Set<String> coverIsbns =
                Set.copyOf(scannedCovers.getOrDefault(sessionId, Map.of()).keySet());
        ScannedCovers covers = new ScannedCovers(coverIsbns, bookCovers.containsKey(sessionId));
        return new ScanSessionRecord(opening.expiresAt(), isbns, covers);
    }
}
