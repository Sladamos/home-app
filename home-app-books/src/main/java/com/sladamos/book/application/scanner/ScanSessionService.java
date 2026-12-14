package com.sladamos.book.application.scanner;

import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.CoverLook;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.domain.details.Isbn;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ScanSessionService {

    private static final Duration SESSION_LENGTH = Duration.ofHours(1);

    private final ScanRelay scanRelay;

    private final BookQueries bookQueries;

    private final Clock clock;

    public ScanSessionService(ScanRelay scanRelay, BookQueries bookQueries, Clock clock) {
        this.scanRelay = scanRelay;
        this.bookQueries = bookQueries;
        this.clock = clock;
    }

    public void start(StartScanSessionCommand command) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(SESSION_LENGTH);
        scanRelay.open(new ScanSessionOpening(command.sessionId(), command.coverFor(), expiresAt));
        scanRelay.closeExpired(now);
    }

    public ScanSessionView session(UUID sessionId) {
        scanRelay.watch(sessionId);
        ScanSessionRecord scanSessionRecord =
                scanRelay.session(sessionId).orElseThrow(() -> new ScanSessionNotFoundException(sessionId));
        Set<String> shelvedIsbns = bookQueries.shelvedIsbn13s();
        ScannedCovers scannedCovers = scanSessionRecord.covers();
        List<ScannedBook> books = scanSessionRecord.isbns().stream()
                .map(isbn -> new ScannedBook(
                        isbn, shelvedIsbns.contains(isbn), scannedCovers.isbns().contains(isbn)))
                .toList();
        List<String> newCoverIsbns = scannedCovers.isbns().stream()
                .filter(isbn -> !scanSessionRecord.isbns().contains(isbn))
                .sorted()
                .toList();
        List<NewCover> newCovers = newCoversOf(newCoverIsbns);
        PhoneCoversView phoneCovers = new PhoneCoversView(newCovers, scannedCovers.forBook());
        boolean expired = !scanSessionRecord.expiresAt().isAfter(clock.instant());
        return new ScanSessionView(scanSessionRecord.expiresAt(), expired, books, phoneCovers);
    }

    public Optional<byte[]> cover(UUID sessionId, String isbn) {
        return scanRelay.cover(sessionId, isbn);
    }

    public Optional<byte[]> bookCover(UUID sessionId) {
        return scanRelay.bookCover(sessionId);
    }

    public void forgetIsbn(UUID sessionId, String isbn) {
        scanRelay.forgetIsbn(sessionId, isbn);
    }

    public void forgetBookCover(UUID sessionId) {
        scanRelay.forgetBookCover(sessionId);
    }

    public void end(UUID sessionId) {
        scanRelay.close(sessionId);
    }

    public void closeExpiredSessions() {
        scanRelay.closeExpired(clock.instant());
    }

    private List<NewCover> newCoversOf(List<String> isbns) {
        if (isbns.isEmpty()) {
            return List.of();
        }
        List<BookSummary> shelf = bookQueries.shelf();
        return isbns.stream()
                .map(isbn -> new NewCover(isbn, booksWithIsbn(shelf, isbn)))
                .toList();
    }

    private List<CoveredBook> booksWithIsbn(List<BookSummary> shelf, String isbn) {
        return shelf.stream()
                .filter(book -> isbn.equals(isbn13Of(book).orElse(null)))
                .map(book -> new CoveredBook(book.id(), book.title(), new CoverLook(book)))
                .toList();
    }

    private Optional<String> isbn13Of(BookSummary book) {
        return Optional.ofNullable(book.details().edition())
                .map(EditionView::isbn)
                .filter(isbn -> !isbn.isBlank())
                .map(Isbn::new)
                .map(Isbn::isbn13Digits);
    }
}
