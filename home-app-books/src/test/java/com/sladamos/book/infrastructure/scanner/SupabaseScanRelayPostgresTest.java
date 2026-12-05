package com.sladamos.book.infrastructure.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.scanner.ScanSecret;
import com.sladamos.book.application.scanner.ScanSecrets;
import com.sladamos.book.application.scanner.ScanSessionOpening;
import com.sladamos.book.application.scanner.ScanSessionRecord;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class SupabaseScanRelayPostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";

    private static final String OWNER_PASSWORD = "homeapp-test";

    private static final String PHOTO_BASE64 = "/9j/AA==";

    private static final String OTHER_PHOTO_BASE64 = "/9j/AQ==";

    private final ScanSecrets scanSecrets = new ScanSecrets();

    private final UUID sessionId = UUID.randomUUID();

    private ScanSecret scanSecret;

    private SupabaseScanRelay supabaseScanRelay;

    @BeforeAll
    static void prepareSupabaseLikeDatabase() throws SQLException {
        executeAsSuperuser(
                "CREATE ROLE anon NOLOGIN",
                "CREATE ROLE authenticated NOLOGIN",
                "CREATE ROLE " + OWNER + " LOGIN PASSWORD '" + OWNER_PASSWORD + "'",
                "GRANT ALL ON SCHEMA public TO " + OWNER,
                "GRANT USAGE ON SCHEMA public TO anon, authenticated",
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER
                        + " IN SCHEMA public GRANT ALL ON TABLES TO anon, authenticated",
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER
                        + " IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO anon, authenticated");
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD)
                .locations("classpath:db/migration/books/common", "classpath:db/migration/books/postgresql")
                .table("flyway_books_history")
                .load()
                .migrate();
    }

    @BeforeEach
    void openSession() {
        DriverManagerDataSource ownerDataSource =
                new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
        ScannerProperties scannerProperties = new ScannerProperties(
                "supabase", "https://abc.supabase.co", "sb_publishable_test", "https://example.org/phone-app");
        supabaseScanRelay = new SupabaseScanRelay(JdbcClient.create(ownerDataSource), scannerProperties);
        scanSecret = scanSecrets.newSecret();
        Instant inAnHour = Instant.now().plus(Duration.ofHours(1));
        supabaseScanRelay.open(new ScanSessionOpening(sessionId, scanSecret.hash(), inAnHour));
    }

    private static void executeAsSuperuser(String... statements) throws SQLException {
        try (Connection connection = superuserConnection();
                Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private static Connection superuserConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private String scanAs(String role, String secret, String isbn) throws SQLException {
        try (Connection connection = superuserConnection()) {
            connection.createStatement().execute("SET ROLE " + role);
            try (PreparedStatement statement = connection.prepareStatement("SELECT add_scanned_isbn(?::uuid, ?, ?)")) {
                statement.setString(1, sessionId.toString());
                statement.setString(2, secret);
                statement.setString(3, isbn);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        }
    }

    private String sendCoverAs(String role, String isbn, String photoBase64) throws SQLException {
        try (Connection connection = superuserConnection()) {
            connection.createStatement().execute("SET ROLE " + role);
            try (PreparedStatement statement =
                    connection.prepareStatement("SELECT add_scanned_cover(?::uuid, ?, ?, ?)")) {
                statement.setString(1, sessionId.toString());
                statement.setString(2, scanSecret.value());
                statement.setString(3, isbn);
                statement.setString(4, photoBase64);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        }
    }

    private List<String> rowsSeenBy(String role, String sql) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection connection = superuserConnection()) {
            connection.createStatement().execute("SET ROLE " + role);
            try (ResultSet resultSet = connection.createStatement().executeQuery(sql)) {
                while (resultSet.next()) {
                    rows.add(resultSet.getString(1));
                }
            }
        }
        return rows;
    }

    private List<String> isbnsOfSession() {
        return supabaseScanRelay
                .session(sessionId)
                .map(ScanSessionRecord::isbns)
                .orElseThrow();
    }

    @Test
    void shouldLetThePhoneAddABookToItsSession() throws SQLException {
        assertThat(scanAs("anon", scanSecret.value(), "9788328708051")).isEqualTo("added");
        assertThat(scanAs("anon", scanSecret.value(), "9788328708051")).isEqualTo("already_scanned");

        assertThat(isbnsOfSession()).containsExactly("9788328708051");
    }

    @Test
    void shouldTellThePhoneThatABookIsAlreadyInTheLibraryWithoutListingIt() throws SQLException {
        executeAsSuperuser(
                "INSERT INTO book (id, favorite, title, isbn) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Eragon', '83-7298-616-5')",
                "INSERT INTO book (id, favorite, title, isbn) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Eldest', '978-83-7298-791-4')");

        assertThat(scanAs("anon", scanSecret.value(), "9788372986160")).isEqualTo("in_library");
        assertThat(scanAs("anon", scanSecret.value(), "9788372987914")).isEqualTo("in_library");

        assertThat(isbnsOfSession()).isEmpty();
    }

    @Test
    void shouldLetThePhoneAddABookThatIsOnlyWishedForOrInTheTrash() throws SQLException {
        executeAsSuperuser(
                "INSERT INTO book (id, favorite, title, isbn, copy_status) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Brisingr', '9788372988443', 'WISHLIST')",
                "INSERT INTO book (id, favorite, title, isbn, trashed_at) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Dziedzictwo', '9788375749649', now())");

        assertThat(scanAs("anon", scanSecret.value(), "9788372988443")).isEqualTo("added");
        assertThat(scanAs("anon", scanSecret.value(), "9788375749649")).isEqualTo("added");
    }

    @Test
    void shouldLetThePhoneAddABookAgainAfterItWasSkipped() throws SQLException {
        scanAs("anon", scanSecret.value(), "9788328708051");
        supabaseScanRelay.forgetIsbn(sessionId, "9788328708051");

        assertThat(scanAs("anon", scanSecret.value(), "9788328708051")).isEqualTo("added");
    }

    @Test
    void shouldNotLetThePhoneCallTheIsbnHelper() {
        assertThatThrownBy(() -> rowsSeenBy("anon", "SELECT scanner_isbn13('83-7298-616-5')"))
                .isInstanceOf(SQLException.class);
    }

    @Test
    void shouldRefuseAWrongSecretAnExpiredSessionAndTextThatIsNotAnIsbn() throws SQLException {
        assertThat(scanAs("anon", "guessed", "9788328708051")).isEqualTo("session_ended");
        assertThat(scanAs("anon", scanSecret.value(), "<script>")).isEqualTo("not_isbn");
        supabaseScanRelay.open(new ScanSessionOpening(
                sessionId, scanSecret.hash(), Instant.now().minusSeconds(1)));
        assertThat(scanAs("anon", scanSecret.value(), "9788328708051")).isEqualTo("session_ended");

        assertThat(isbnsOfSession()).isEmpty();
    }

    @Test
    void shouldKeepTheSessionOpenForAnHourAfterEveryScan() throws SQLException {
        supabaseScanRelay.open(new ScanSessionOpening(
                sessionId, scanSecret.hash(), Instant.now().plus(Duration.ofMinutes(5))));

        scanAs("anon", scanSecret.value(), "9788328708051");

        assertThat(supabaseScanRelay.session(sessionId))
                .map(ScanSessionRecord::expiresAt)
                .hasValueSatisfying(
                        expiresAt -> assertThat(expiresAt).isAfter(Instant.now().plus(Duration.ofMinutes(55))));
    }

    @Test
    void shouldKeepTheCoverOfAScannedBookAndOfTheChosenBookAndReplaceItWhenSentAgain() throws SQLException {
        assertThat(sendCoverAs("anon", "9788328708051", PHOTO_BASE64)).isEqualTo("added");
        assertThat(sendCoverAs("anon", null, PHOTO_BASE64)).isEqualTo("added");
        assertThat(sendCoverAs("anon", "9788328708051", OTHER_PHOTO_BASE64)).isEqualTo("added");

        ScanSessionRecord scanSessionRecord =
                supabaseScanRelay.session(sessionId).orElseThrow();
        assertThat(scanSessionRecord.covers().isbns()).containsExactly("9788328708051");
        assertThat(scanSessionRecord.covers().forBook()).isTrue();
        assertThat(supabaseScanRelay.cover(sessionId, "9788328708051"))
                .hasValueSatisfying(photo -> assertThat(photo).hasSize(4));
        assertThat(supabaseScanRelay.bookCover(sessionId)).isPresent();
    }

    @Test
    void shouldRefuseCoversThatAreNotPhotosOrComeWithAWrongIsbn() throws SQLException {
        assertThat(sendCoverAs("anon", "9788328708051", "PHNjcmlwdD4=")).isEqualTo("not_photo");
        assertThat(sendCoverAs("anon", "9788328708051", "not base64 at all!")).isEqualTo("not_photo");
        assertThat(sendCoverAs("anon", "12345", PHOTO_BASE64)).isEqualTo("not_isbn");
        assertThat(sendCoverAs("anon", "9788328708051", "A".repeat(2_800_004))).isEqualTo("too_big");

        assertThat(supabaseScanRelay.session(sessionId).orElseThrow().covers().isbns())
                .isEmpty();
    }

    @Test
    void shouldForgetACoverWithItsBookAndEveryCoverWhenTheSessionEnds() throws SQLException {
        sendCoverAs("anon", "9788328708051", PHOTO_BASE64);
        sendCoverAs("anon", null, PHOTO_BASE64);

        supabaseScanRelay.forgetIsbn(sessionId, "9788328708051");
        supabaseScanRelay.forgetBookCover(sessionId);
        assertThat(supabaseScanRelay.cover(sessionId, "9788328708051")).isEmpty();
        assertThat(supabaseScanRelay.bookCover(sessionId)).isEmpty();

        sendCoverAs("anon", "9788328708051", PHOTO_BASE64);
        supabaseScanRelay.close(sessionId);
        assertThat(rowsSeenBy(OWNER, "SELECT isbn FROM scanned_cover WHERE session_id = '" + sessionId + "'"))
                .isEmpty();
    }

    @Test
    void shouldHideEveryTableFromThePublicKey() throws SQLException {
        scanAs("anon", scanSecret.value(), "9788328708051");

        assertThat(rowsSeenBy("anon", "SELECT isbn FROM scanned_isbn")).isEmpty();
        assertThat(rowsSeenBy("anon", "SELECT secret_hash FROM scan_session")).isEmpty();
        assertThat(rowsSeenBy("anon", "SELECT isbn FROM scanned_cover")).isEmpty();
        assertThat(rowsSeenBy("anon", "SELECT version FROM flyway_books_history"))
                .isEmpty();
        assertThat(rowsSeenBy(OWNER, "SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND NOT rowsecurity"))
                .isEmpty();
    }

    @Test
    void shouldNotLetSignedInUsersCallTheScannerFunction() {
        assertThatThrownBy(() -> scanAs("authenticated", scanSecret.value(), "9788328708051"))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("permission denied");
    }

    @Test
    void shouldForgetBooksAndRemoveEverythingWhenTheSessionEnds() throws SQLException {
        scanAs("anon", scanSecret.value(), "9788328708051");
        scanAs("anon", scanSecret.value(), "9791032305690");

        supabaseScanRelay.forgetIsbn(sessionId, "9788328708051");
        assertThat(isbnsOfSession()).containsExactly("9791032305690");

        supabaseScanRelay.close(sessionId);
        assertThat(supabaseScanRelay.session(sessionId)).isEmpty();
        assertThat(rowsSeenBy(OWNER, "SELECT isbn FROM scanned_isbn WHERE session_id = '" + sessionId + "'"))
                .isEmpty();
    }

    @Test
    void shouldCloseOnlyExpiredSessions() {
        UUID expired = UUID.randomUUID();
        supabaseScanRelay.open(
                new ScanSessionOpening(expired, scanSecret.hash(), Instant.now().minusSeconds(60)));

        supabaseScanRelay.closeExpired(Instant.now());

        assertThat(supabaseScanRelay.session(expired)).isEmpty();
        assertThat(supabaseScanRelay.session(sessionId))
                .map(ScanSessionRecord::expiresAt)
                .isPresent();
    }
}
