package com.sladamos.book.infrastructure.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.scanner.ScanSessionOpening;
import com.sladamos.book.application.scanner.ScanSessionRecord;
import com.sladamos.core.phone.infrastructure.PhoneMigrations;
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
import java.util.Optional;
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

    private static final String PHONE_ID = "6b0f5f0e-2a53-4f0c-9a55-2f1f5d0c7a11";

    private static final String PHONE_KEY = "phone-key";

    private final UUID sessionId = UUID.randomUUID();

    private SupabaseScanRelay supabaseScanRelay;

    @BeforeAll
    static void prepareSupabaseLikeDatabase() throws SQLException {
        executeAsSuperuser(
                "CREATE ROLE anon NOLOGIN",
                "CREATE ROLE authenticated NOLOGIN",
                "CREATE ROLE " + OWNER + " LOGIN PASSWORD '" + OWNER_PASSWORD + "'",
                "GRANT ALL ON SCHEMA public TO " + OWNER,
                "GRANT CREATE ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + OWNER,
                "GRANT USAGE ON SCHEMA public TO anon, authenticated",
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER
                        + " IN SCHEMA public GRANT ALL ON TABLES TO anon, authenticated",
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER
                        + " IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO anon, authenticated");
        PhoneMigrations phoneMigrations = new PhoneMigrations(ownerDataSource());
        phoneMigrations.migrate();
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD)
                .locations("classpath:db/migration/books/common", "classpath:db/migration/books/postgresql")
                .table("flyway_books_history")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load()
                .migrate();
    }

    @BeforeEach
    void openSessionForAConnectedPhone() throws SQLException {
        supabaseScanRelay = new SupabaseScanRelay(JdbcClient.create(ownerDataSource()));
        executeAsSuperuser(
                "DELETE FROM scan_session WHERE NOT permanent",
                "DELETE FROM scanned_isbn",
                "DELETE FROM scanned_cover",
                "DELETE FROM home_app.phone",
                "INSERT INTO home_app.phone (id, name, key_hash, last_seen_at) VALUES ('" + PHONE_ID
                        + "', 'Pixel 8', encode(sha256('" + PHONE_KEY + "'), 'hex'), now())");
        openUntil(Instant.now().plus(Duration.ofHours(1)));
    }

    private static DriverManagerDataSource ownerDataSource() {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
    }

    private void openUntil(Instant expiresAt) {
        supabaseScanRelay.open(new ScanSessionOpening(sessionId, Optional.empty(), expiresAt));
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

    private String answerTo(String role, String sql, String... values) throws SQLException {
        try (Connection connection = superuserConnection()) {
            connection.createStatement().execute("SET ROLE " + role);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (int index = 0; index < values.length; index++) {
                    statement.setString(index + 1, values[index]);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        }
    }

    private String scanWith(String phoneKey, String isbn) throws SQLException {
        String session = sessionId.toString();
        return answerTo("anon", "SELECT add_phone_isbn(?::uuid, ?, ?::uuid, ?)", PHONE_ID, phoneKey, session, isbn);
    }

    private String scan(String isbn) throws SQLException {
        return scanWith(PHONE_KEY, isbn);
    }

    private String sendCoverWith(String phoneKey, String isbn, String photoBase64) throws SQLException {
        return answerTo(
                "anon",
                "SELECT add_phone_cover(?::uuid, ?, ?::uuid, ?, ?)",
                PHONE_ID,
                phoneKey,
                sessionId.toString(),
                isbn,
                photoBase64);
    }

    private String sendCover(String isbn, String photoBase64) throws SQLException {
        return sendCoverWith(PHONE_KEY, isbn, photoBase64);
    }

    private String openSessionSeenWith(String phoneKey, String field) throws SQLException {
        return answerTo("anon", "SELECT open_scan_session(?::uuid, ?) ->> ?", PHONE_ID, phoneKey, field);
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

    private UUID waitingId() {
        return supabaseScanRelay.waiting().sessionId();
    }

    private String scanToWait(String isbn) throws SQLException {
        return answerTo(
                "anon",
                "SELECT add_phone_isbn(?::uuid, ?, ?::uuid, ?)",
                PHONE_ID,
                PHONE_KEY,
                waitingId().toString(),
                isbn);
    }

    private String sendCoverToWait(String isbn) throws SQLException {
        return answerTo(
                "anon",
                "SELECT add_phone_cover(?::uuid, ?, ?::uuid, ?, ?)",
                PHONE_ID,
                PHONE_KEY,
                waitingId().toString(),
                isbn,
                PHOTO_BASE64);
    }

    private List<String> isbnsOfSession() {
        return supabaseScanRelay
                .session(sessionId)
                .map(ScanSessionRecord::isbns)
                .orElseThrow();
    }

    @Test
    void shouldLetThePhoneAddABookToItsSession() throws SQLException {
        assertThat(scan("9788328708051")).isEqualTo("added");
        assertThat(scan("9788328708051")).isEqualTo("already_scanned");

        assertThat(isbnsOfSession()).containsExactly("9788328708051");
    }

    @Test
    void shouldTellThePhoneThatABookIsAlreadyInTheLibraryWithoutListingIt() throws SQLException {
        executeAsSuperuser(
                "INSERT INTO book (id, favorite, title, isbn) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Eragon', '83-7298-616-5')",
                "INSERT INTO book (id, favorite, title, isbn) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Eldest', '978-83-7298-791-4')");

        assertThat(scan("9788372986160")).isEqualTo("in_library");
        assertThat(scan("9788372987914")).isEqualTo("in_library");

        assertThat(isbnsOfSession()).isEmpty();
    }

    @Test
    void shouldLetThePhoneAddABookThatIsOnlyWishedForOrInTheTrash() throws SQLException {
        executeAsSuperuser(
                "INSERT INTO book (id, favorite, title, isbn, copy_status) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Brisingr', '9788372988443', 'WISHLIST')",
                "INSERT INTO book (id, favorite, title, isbn, trashed_at) VALUES ('" + UUID.randomUUID()
                        + "', false, 'Dziedzictwo', '9788375749649', now())");

        assertThat(scan("9788372988443")).isEqualTo("added");
        assertThat(scan("9788375749649")).isEqualTo("added");
    }

    @Test
    void shouldLetThePhoneAddABookAgainAfterItWasSkipped() throws SQLException {
        scan("9788328708051");
        supabaseScanRelay.forgetIsbn(sessionId, "9788328708051");

        assertThat(scan("9788328708051")).isEqualTo("added");
    }

    @Test
    void shouldNotLetThePhoneCallTheIsbnHelper() {
        assertThatThrownBy(() -> rowsSeenBy("anon", "SELECT scanner_isbn13('83-7298-616-5')"))
                .isInstanceOf(SQLException.class);
    }

    @Test
    void shouldRefuseAPhoneThatIsNotConnected() throws SQLException {
        assertThat(scanWith("guessed", "9788328708051")).isEqualTo("disconnected");
        assertThat(sendCoverWith("guessed", "9788328708051", PHOTO_BASE64)).isEqualTo("disconnected");
        assertThat(openSessionSeenWith("guessed", "status")).isEqualTo("disconnected");
        assertThat(openSessionSeenWith("guessed", "session")).isNull();

        executeAsSuperuser("DELETE FROM home_app.phone");

        assertThat(scan("9788328708051")).isEqualTo("disconnected");
        assertThat(isbnsOfSession()).isEmpty();
    }

    @Test
    void shouldRefuseAnExpiredSessionAndTextThatIsNotAnIsbn() throws SQLException {
        assertThat(scan("<script>")).isEqualTo("not_isbn");
        openUntil(Instant.now().minusSeconds(1));

        assertThat(scan("9788328708051")).isEqualTo("session_ended");
        assertThat(sendCover("9788328708051", PHOTO_BASE64)).isEqualTo("session_ended");

        assertThat(isbnsOfSession()).isEmpty();
    }

    @Test
    void shouldShowThePhoneTheNewestSessionThatTheComputerWatches() throws SQLException {
        assertThat(openSessionSeenWith(PHONE_KEY, "session")).isEqualTo(sessionId.toString());
        assertThat(openSessionSeenWith(PHONE_KEY, "coverFor")).isNull();
        UUID coverSession = UUID.randomUUID();
        Instant inAnHour = Instant.now().plus(Duration.ofHours(1));

        supabaseScanRelay.open(new ScanSessionOpening(coverSession, Optional.of("Potop"), inAnHour));
        assertThat(openSessionSeenWith(PHONE_KEY, "session")).isEqualTo(coverSession.toString());
        assertThat(openSessionSeenWith(PHONE_KEY, "coverFor")).isEqualTo("Potop");

        supabaseScanRelay.close(coverSession);
        assertThat(openSessionSeenWith(PHONE_KEY, "session")).isEqualTo(sessionId.toString());
    }

    @Test
    void shouldLetThePhoneScanWhileNoComputerIsWatching() throws SQLException {
        executeAsSuperuser("UPDATE scan_session SET watched_at = now() - interval '3 minutes'");
        assertThat(openSessionSeenWith(PHONE_KEY, "status")).isEqualTo("open");
        assertThat(openSessionSeenWith(PHONE_KEY, "session"))
                .isEqualTo(waitingId().toString());
        assertThat(openSessionSeenWith(PHONE_KEY, "coverFor")).isNull();

        supabaseScanRelay.watch(sessionId);

        assertThat(openSessionSeenWith(PHONE_KEY, "session")).isEqualTo(sessionId.toString());
    }

    @Test
    void shouldCountEveryWaitingBookOnceAndKeepThemUntilTheyAreForgotten() throws SQLException {
        assertThat(supabaseScanRelay.waiting().books()).isZero();
        assertThat(scanToWait("9788328708051")).isEqualTo("added");
        assertThat(sendCoverToWait("9788328708051")).isEqualTo("added");
        assertThat(sendCoverToWait("9791032305690")).isEqualTo("added");

        supabaseScanRelay.close(waitingId());
        supabaseScanRelay.closeExpired(Instant.now().plus(Duration.ofDays(400)));

        assertThat(supabaseScanRelay.waiting().books()).isEqualTo(2);
        supabaseScanRelay.forgetIsbn(waitingId(), "9788328708051");
        assertThat(supabaseScanRelay.waiting().books()).isEqualTo(1);
    }

    private String longWaitingWith(String phoneKey) throws SQLException {
        return answerTo("anon", "SELECT books_long_waiting(?::uuid, ?)::text", PHONE_ID, phoneKey);
    }

    @Test
    void shouldCountOnlyBooksThatWaitForTheComputerForThreeDaysOrMore() throws SQLException {
        assertThat(scanToWait("9788328708051")).isEqualTo("added");
        assertThat(sendCoverToWait("9788328708051")).isEqualTo("added");
        assertThat(sendCoverToWait("9791032305690")).isEqualTo("added");
        assertThat(scanToWait("9788375780598")).isEqualTo("added");
        assertThat(scan("9788324631766")).isEqualTo("added");
        executeAsSuperuser(
                "UPDATE scanned_isbn SET scanned_at = now() - interval '4 days'"
                        + " WHERE isbn IN ('9788328708051', '9788324631766')",
                "UPDATE scanned_cover SET sent_at = now() - interval '3 days 1 minute'",
                "UPDATE scanned_isbn SET scanned_at = now() - interval '2 days' WHERE isbn = '9788375780598'");

        assertThat(longWaitingWith(PHONE_KEY)).isEqualTo("{\"books\": 2}");
    }

    @Test
    void shouldTellNothingAboutWaitingBooksToAPhoneThatIsNotConnected() throws SQLException {
        assertThat(scanToWait("9788328708051")).isEqualTo("added");
        executeAsSuperuser("UPDATE scanned_isbn SET scanned_at = now() - interval '5 days'");

        assertThat(longWaitingWith("wrong-key")).isEqualTo("{\"books\": 0}");
        assertThatThrownBy(
                        () -> answerTo("authenticated", "SELECT books_long_waiting(?::uuid, ?)", PHONE_ID, PHONE_KEY))
                .hasMessageContaining("permission denied");
    }

    @Test
    void shouldMoveBooksScannedForAPageOfThePreviousVersionToTheWaitingOnes() throws SQLException {
        scanToWait("9788328708051");
        scan("9788328708051");
        scan("9788366575578");
        sendCover("9788366575578", PHOTO_BASE64);
        sendCover(null, PHOTO_BASE64);

        supabaseScanRelay.moveScansToWaiting();

        ScanSessionRecord waiting = supabaseScanRelay.session(waitingId()).orElseThrow();
        assertThat(waiting.isbns()).containsExactlyInAnyOrder("9788328708051", "9788366575578");
        assertThat(waiting.covers().isbns()).containsExactly("9788366575578");
        assertThat(waiting.covers().forBook()).isFalse();
        assertThat(supabaseScanRelay.session(sessionId)).isEmpty();
        assertThat(openSessionSeenWith(PHONE_KEY, "session"))
                .isEqualTo(waitingId().toString());
        assertThat(scan("9788366575981")).isEqualTo("session_ended");
    }

    @Test
    void shouldLeaveTheSessionThatWaitsForTheCoverOfOneBook() throws SQLException {
        UUID coverSession = UUID.randomUUID();
        Instant inAnHour = Instant.now().plus(Duration.ofHours(1));
        supabaseScanRelay.open(new ScanSessionOpening(coverSession, Optional.of("Potop"), inAnHour));

        supabaseScanRelay.moveScansToWaiting();
        supabaseScanRelay.moveScansToWaiting();

        assertThat(openSessionSeenWith(PHONE_KEY, "session")).isEqualTo(coverSession.toString());
        assertThat(supabaseScanRelay.waiting().books()).isZero();
    }

    @Test
    void shouldNotKeepACoverThatBelongsToNoBook() throws SQLException {
        assertThat(sendCoverToWait(null)).isEqualTo("not_isbn");

        assertThat(supabaseScanRelay.bookCover(waitingId())).isEmpty();
    }

    @Test
    void shouldRefuseMoreCoversThanTheDatabaseHasRoomFor() throws SQLException {
        executeAsSuperuser("INSERT INTO scanned_cover (session_id, isbn, photo) SELECT '" + waitingId()
                + "', '9788328708051', decode(repeat('00', 59999998), 'hex')");

        assertThat(sendCover("9791032305690", PHOTO_BASE64)).isEqualTo("session_full");
        assertThat(sendCoverToWait("9788328708051")).isEqualTo("added");
        assertThat(sendCover("9791032305690", PHOTO_BASE64)).isEqualTo("added");
    }

    @Test
    void shouldRefuseMoreBooksThanTheListHolds() throws SQLException {
        executeAsSuperuser("INSERT INTO scanned_isbn (session_id, isbn) SELECT '" + waitingId()
                + "', '978' || lpad(number::text, 10, '0') FROM generate_series(1, 300) AS number");

        assertThat(scanToWait("9788328708051")).isEqualTo("session_full");
    }

    @Test
    void shouldKeepTheSessionOpenForAnHourAfterEveryScan() throws SQLException {
        openUntil(Instant.now().plus(Duration.ofMinutes(5)));

        scan("9788328708051");

        assertThat(supabaseScanRelay.session(sessionId))
                .map(ScanSessionRecord::expiresAt)
                .hasValueSatisfying(
                        expiresAt -> assertThat(expiresAt).isAfter(Instant.now().plus(Duration.ofMinutes(55))));
    }

    @Test
    void shouldKeepTheCoverOfAScannedBookAndOfTheChosenBookAndReplaceItWhenSentAgain() throws SQLException {
        assertThat(sendCover("9788328708051", PHOTO_BASE64)).isEqualTo("added");
        assertThat(sendCover(null, PHOTO_BASE64)).isEqualTo("added");
        assertThat(sendCover("9788328708051", OTHER_PHOTO_BASE64)).isEqualTo("added");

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
        assertThat(sendCover("9788328708051", "PHNjcmlwdD4=")).isEqualTo("not_photo");
        assertThat(sendCover("9788328708051", "not base64 at all!")).isEqualTo("not_photo");
        assertThat(sendCover("12345", PHOTO_BASE64)).isEqualTo("not_isbn");
        assertThat(sendCover("9788328708051", "A".repeat(2_800_004))).isEqualTo("too_big");

        assertThat(supabaseScanRelay.session(sessionId).orElseThrow().covers().isbns())
                .isEmpty();
    }

    @Test
    void shouldForgetACoverWithItsBookAndEveryCoverWhenTheSessionEnds() throws SQLException {
        sendCover("9788328708051", PHOTO_BASE64);
        sendCover(null, PHOTO_BASE64);

        supabaseScanRelay.forgetIsbn(sessionId, "9788328708051");
        supabaseScanRelay.forgetBookCover(sessionId);
        assertThat(supabaseScanRelay.cover(sessionId, "9788328708051")).isEmpty();
        assertThat(supabaseScanRelay.bookCover(sessionId)).isEmpty();

        sendCover("9788328708051", PHOTO_BASE64);
        supabaseScanRelay.close(sessionId);
        assertThat(rowsSeenBy(OWNER, "SELECT isbn FROM scanned_cover WHERE session_id = '" + sessionId + "'"))
                .isEmpty();
    }

    @Test
    void shouldHideEveryTableFromThePublicKey() throws SQLException {
        scan("9788328708051");

        assertThat(rowsSeenBy("anon", "SELECT isbn FROM scanned_isbn")).isEmpty();
        assertThat(rowsSeenBy("anon", "SELECT id::text FROM scan_session")).isEmpty();
        assertThat(rowsSeenBy("anon", "SELECT isbn FROM scanned_cover")).isEmpty();
        assertThat(rowsSeenBy("anon", "SELECT version FROM flyway_books_history"))
                .isEmpty();
        assertThat(rowsSeenBy(OWNER, "SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND NOT rowsecurity"))
                .isEmpty();
    }

    @Test
    void shouldNotLetSignedInUsersCallTheScannerFunctions() {
        assertThatThrownBy(() -> answerTo("authenticated", "SELECT open_scan_session(gen_random_uuid(), 'x')"))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("permission denied");
    }

    @Test
    void shouldForgetBooksAndRemoveEverythingWhenTheSessionEnds() throws SQLException {
        scan("9788328708051");
        scan("9791032305690");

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
                new ScanSessionOpening(expired, Optional.empty(), Instant.now().minusSeconds(60)));

        supabaseScanRelay.closeExpired(Instant.now());

        assertThat(supabaseScanRelay.session(expired)).isEmpty();
        assertThat(supabaseScanRelay.session(sessionId))
                .map(ScanSessionRecord::expiresAt)
                .isPresent();
    }
}
