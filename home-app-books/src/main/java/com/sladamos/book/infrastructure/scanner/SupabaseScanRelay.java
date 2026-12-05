package com.sladamos.book.infrastructure.scanner;

import com.sladamos.book.application.scanner.RelayAddress;
import com.sladamos.book.application.scanner.ScanRelay;
import com.sladamos.book.application.scanner.ScanSessionOpening;
import com.sladamos.book.application.scanner.ScanSessionRecord;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
@ConditionalOnProperty(name = "books.scanner.relay", havingValue = "supabase")
public class SupabaseScanRelay implements ScanRelay {

    private final JdbcClient jdbcClient;

    private final ScannerProperties scannerProperties;

    public SupabaseScanRelay(JdbcClient jdbcClient, ScannerProperties scannerProperties) {
        this.jdbcClient = jdbcClient;
        this.scannerProperties = scannerProperties;
    }

    @Override
    public Optional<RelayAddress> address() {
        return Optional.of(new RelayAddress(scannerProperties.projectUrl(), scannerProperties.publishableKey()));
    }

    @Override
    public void open(ScanSessionOpening scanSessionOpening) {
        jdbcClient
                .sql(
                        """
                        INSERT INTO scan_session (id, secret_hash, expires_at) VALUES (:id, :secretHash, :expiresAt)
                        ON CONFLICT (id) DO UPDATE SET secret_hash = excluded.secret_hash, expires_at = excluded.expires_at
                        """)
                .param("id", scanSessionOpening.sessionId())
                .param("secretHash", scanSessionOpening.secretHash())
                .param("expiresAt", timestampOf(scanSessionOpening.expiresAt()))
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
        return expiresAt.map(expiry -> new ScanSessionRecord(expiry.toInstant(), isbnsOf(sessionId)));
    }

    @Override
    public void forgetIsbn(UUID sessionId, String isbn) {
        jdbcClient
                .sql("DELETE FROM scanned_isbn WHERE session_id = :sessionId AND isbn = :isbn")
                .param("sessionId", sessionId)
                .param("isbn", isbn)
                .update();
    }

    @Override
    public void close(UUID sessionId) {
        jdbcClient
                .sql("DELETE FROM scan_session WHERE id = :id")
                .param("id", sessionId)
                .update();
    }

    @Override
    public void closeExpired(Instant now) {
        jdbcClient
                .sql("DELETE FROM scan_session WHERE expires_at <= :now")
                .param("now", timestampOf(now))
                .update();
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
