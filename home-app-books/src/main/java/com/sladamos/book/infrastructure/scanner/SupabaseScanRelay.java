package com.sladamos.book.infrastructure.scanner;

import com.sladamos.book.application.scanner.ScanRelay;
import com.sladamos.book.application.scanner.ScanSessionOpening;
import com.sladamos.book.application.scanner.ScanSessionRecord;
import com.sladamos.book.application.scanner.ScannedCovers;
import com.sladamos.book.application.scanner.WaitingScans;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
@ConditionalOnProperty(name = "books.scanner.relay", havingValue = "supabase")
public class SupabaseScanRelay implements ScanRelay {

    private final JdbcClient jdbcClient;

    public SupabaseScanRelay(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void moveScansToWaiting() {
        List<UUID> sessionIds = jdbcClient
                .sql("SELECT id FROM scan_session WHERE cover_for IS NULL AND NOT permanent ORDER BY id FOR UPDATE")
                .query(UUID.class)
                .list();
        sessionIds.forEach(this::moveToWaiting);
    }

    @Override
    @Transactional(readOnly = true)
    public WaitingScans waiting() {
        return jdbcClient
                .sql(
                        """
                        SELECT s.id, (
                            SELECT count(*) FROM (
                                SELECT i.isbn FROM scanned_isbn i WHERE i.session_id = s.id
                                UNION
                                SELECT c.isbn FROM scanned_cover c WHERE c.session_id = s.id
                            ) AS waiting
                        ) AS books
                        FROM scan_session s
                        WHERE s.permanent
                        """)
                .query((row, position) -> waitingScansOf(row))
                .single();
    }

    @Override
    public void open(ScanSessionOpening scanSessionOpening) {
        jdbcClient
                .sql(
                        """
                        INSERT INTO scan_session (id, cover_for, expires_at) VALUES (:id, :coverFor, :expiresAt)
                        ON CONFLICT (id) DO UPDATE SET cover_for = excluded.cover_for, expires_at = excluded.expires_at,
                            opened_at = now(), watched_at = now()
                        """)
                .param("id", scanSessionOpening.sessionId())
                .param("coverFor", scanSessionOpening.coverFor().orElse(null), Types.VARCHAR)
                .param("expiresAt", timestampOf(scanSessionOpening.expiresAt()))
                .update();
    }

    @Override
    public void watch(UUID sessionId) {
        jdbcClient
                .sql("UPDATE scan_session SET watched_at = now()"
                        + " WHERE id = :id AND watched_at < now() - interval '30 seconds'")
                .param("id", sessionId)
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ScanSessionRecord> session(UUID sessionId) {
        Optional<OffsetDateTime> expiresAt = jdbcClient
                .sql("SELECT expires_at FROM scan_session WHERE id = :id")
                .param("id", sessionId)
                .query(OffsetDateTime.class)
                .optional();
        return expiresAt.map(expiry -> recordOf(sessionId, expiry));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<byte[]> cover(UUID sessionId, String isbn) {
        return jdbcClient
                .sql("SELECT photo FROM scanned_cover WHERE session_id = :sessionId AND isbn = :isbn")
                .param("sessionId", sessionId)
                .param("isbn", isbn)
                .query(byte[].class)
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<byte[]> bookCover(UUID sessionId) {
        return jdbcClient
                .sql("SELECT photo FROM scanned_cover WHERE session_id = :sessionId AND isbn IS NULL")
                .param("sessionId", sessionId)
                .query(byte[].class)
                .optional();
    }

    @Override
    public void forgetIsbn(UUID sessionId, String isbn) {
        jdbcClient
                .sql("DELETE FROM scanned_isbn WHERE session_id = :sessionId AND isbn = :isbn")
                .param("sessionId", sessionId)
                .param("isbn", isbn)
                .update();
        jdbcClient
                .sql("DELETE FROM scanned_cover WHERE session_id = :sessionId AND isbn = :isbn")
                .param("sessionId", sessionId)
                .param("isbn", isbn)
                .update();
    }

    @Override
    public void forgetBookCover(UUID sessionId) {
        jdbcClient
                .sql("DELETE FROM scanned_cover WHERE session_id = :sessionId AND isbn IS NULL")
                .param("sessionId", sessionId)
                .update();
    }

    @Override
    public void close(UUID sessionId) {
        jdbcClient
                .sql("DELETE FROM scan_session WHERE id = :id AND NOT permanent")
                .param("id", sessionId)
                .update();
    }

    @Override
    public void closeExpired(Instant now) {
        jdbcClient
                .sql("DELETE FROM scan_session WHERE expires_at <= :now AND NOT permanent")
                .param("now", timestampOf(now))
                .update();
    }

    private void moveToWaiting(UUID sessionId) {
        jdbcClient
                .sql(
                        """
                        INSERT INTO scanned_isbn (session_id, isbn, scanned_at)
                        SELECT s.id, i.isbn, i.scanned_at FROM scanned_isbn i, scan_session s
                        WHERE i.session_id = :id AND s.permanent
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", sessionId)
                .update();
        jdbcClient
                .sql(
                        """
                        INSERT INTO scanned_cover (session_id, isbn, photo, sent_at)
                        SELECT s.id, c.isbn, c.photo, c.sent_at FROM scanned_cover c, scan_session s
                        WHERE c.session_id = :id AND c.isbn IS NOT NULL AND s.permanent
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", sessionId)
                .update();
        close(sessionId);
    }

    private WaitingScans waitingScansOf(ResultSet row) throws SQLException {
        UUID sessionId = row.getObject("id", UUID.class);
        int books = row.getInt("books");
        return new WaitingScans(sessionId, books);
    }

    private ScanSessionRecord recordOf(UUID sessionId, OffsetDateTime expiresAt) {
        List<String> isbns = isbnsOf(sessionId);
        ScannedCovers scannedCovers = coversOf(sessionId);
        return new ScanSessionRecord(expiresAt.toInstant(), isbns, scannedCovers);
    }

    private ScannedCovers coversOf(UUID sessionId) {
        List<Optional<String>> coverIsbns = jdbcClient
                .sql("SELECT isbn FROM scanned_cover WHERE session_id = :sessionId")
                .param("sessionId", sessionId)
                .query((row, number) -> Optional.ofNullable(row.getString("isbn")))
                .list();
        Set<String> isbns = coverIsbns.stream().flatMap(Optional::stream).collect(Collectors.toSet());
        boolean forBook = coverIsbns.stream().anyMatch(Optional::isEmpty);
        return new ScannedCovers(isbns, forBook);
    }

    private List<String> isbnsOf(UUID sessionId) {
        return jdbcClient
                .sql("SELECT isbn FROM scanned_isbn WHERE session_id = :sessionId ORDER BY scanned_at, isbn")
                .param("sessionId", sessionId)
                .query(String.class)
                .list();
    }

    private OffsetDateTime timestampOf(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
