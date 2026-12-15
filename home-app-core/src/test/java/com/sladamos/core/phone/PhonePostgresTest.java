package com.sladamos.core.phone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.phone.application.PairingCodePicture;
import com.sladamos.core.phone.application.PhoneAppDownload;
import com.sladamos.core.phone.application.PhonePairingNotFoundException;
import com.sladamos.core.phone.application.PhonePairingService;
import com.sladamos.core.phone.application.PhonePairingView;
import com.sladamos.core.phone.application.PhoneSecret;
import com.sladamos.core.phone.application.PhoneSecrets;
import com.sladamos.core.phone.application.PhoneService;
import com.sladamos.core.phone.application.PhoneView;
import com.sladamos.core.phone.application.RelayAddress;
import com.sladamos.core.phone.infrastructure.PhoneMigrations;
import com.sladamos.core.phone.infrastructure.SupabasePhoneRelay;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PhonePostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";

    private static final String OWNER_PASSWORD = "homeapp-test";

    private final UUID pairingId = UUID.randomUUID();

    private final UUID phoneId = UUID.randomUUID();

    private final PhoneSecret phoneKey = new PhoneSecrets().newSecret();

    private PhonePairingService phonePairingService;

    private PhoneService phoneService;

    private String shownCode;

    @BeforeAll
    static void prepareSupabaseLikeDatabase() throws SQLException {
        executeAsSuperuser(
                "CREATE ROLE anon NOLOGIN",
                "CREATE ROLE authenticated NOLOGIN",
                "CREATE ROLE " + OWNER + " LOGIN PASSWORD '" + OWNER_PASSWORD + "'",
                "GRANT ALL ON SCHEMA public TO " + OWNER,
                "GRANT USAGE ON SCHEMA public TO anon, authenticated",
                "GRANT CREATE ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + OWNER,
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER + " IN SCHEMA public"
                        + " GRANT ALL ON TABLES TO anon, authenticated",
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER + " IN SCHEMA public"
                        + " GRANT EXECUTE ON FUNCTIONS TO anon, authenticated");
        PhoneMigrations phoneMigrations = new PhoneMigrations(ownerDataSource());
        phoneMigrations.migrate();
    }

    @BeforeEach
    void startWithoutPhones() throws SQLException {
        executeAsSuperuser("DELETE FROM home_app.phone", "DELETE FROM home_app.phone_pairing");
        RelayAddress relayAddress = new RelayAddress("https://abc.supabase.co", "sb_publishable_test");
        JdbcClient jdbcClient = JdbcClient.create(ownerDataSource());
        SupabasePhoneRelay phoneRelay = new SupabasePhoneRelay(jdbcClient, relayAddress);
        PairingCodePicture codePicture = code -> code.getBytes(StandardCharsets.UTF_8);
        phonePairingService = new PhonePairingService(phoneRelay, codePicture);
        phoneService = new PhoneService(phoneRelay, new PhoneAppDownload("https://example.org/phone-app"));
        byte[] code = phonePairingService.start(pairingId).codePng();
        shownCode = new String(code, StandardCharsets.UTF_8);
    }

    private static DriverManagerDataSource ownerDataSource() {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
    }

    private static Connection superuserConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static void executeAsSuperuser(String... statements) throws SQLException {
        try (Connection connection = superuserConnection();
                Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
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

    private String secretInTheCode() {
        return shownCode.substring(shownCode.indexOf("&secret=") + "&secret=".length());
    }

    private String claim(UUID claimingPhone, String name, String keyHash) throws SQLException {
        return answerTo(
                "anon",
                "SELECT claim_phone_pairing(?::uuid, ?, ?::uuid, ?, ?)",
                pairingId.toString(),
                secretInTheCode(),
                claimingPhone.toString(),
                name,
                keyHash);
    }

    private String statusWith(String key) throws SQLException {
        return answerTo("anon", "SELECT phone_status(?::uuid, ?)", phoneId.toString(), key);
    }

    private void connectPhone() throws SQLException {
        claim(phoneId, "Pixel 8", phoneKey.hash());
        phonePairingService.confirm(pairingId);
    }

    @Test
    void connectsAPhoneOnlyAfterTheComputerConfirmsIt() throws SQLException {
        assertThat(shownCode)
                .startsWith("homeapp-phone:1?url=https%3A%2F%2Fabc.supabase.co&key=sb_publishable_test&pairing="
                        + pairingId + "&secret=");

        String number = claim(phoneId, "Pixel 8", phoneKey.hash());

        PhonePairingView waiting = phonePairingService.pairing(pairingId);
        assertThat(number).matches("[1-9][0-9]{3}");
        assertThat(waiting.waitingPhone().name()).isEqualTo("Pixel 8");
        assertThat(waiting.waitingPhone().number()).isEqualTo(number);
        assertThat(statusWith(phoneKey.value())).isEqualTo("waiting");
        assertThat(phoneService.phones().phones()).isEmpty();

        phonePairingService.confirm(pairingId);

        assertThat(statusWith(phoneKey.value())).isEqualTo("connected");
        assertThat(phoneService.phones().phones()).extracting(PhoneView::name).containsExactly("Pixel 8");
    }

    @Test
    void letsOnlyOnePhoneUseACode() throws SQLException {
        String number = claim(phoneId, "Pixel 8", phoneKey.hash());

        assertThat(claim(phoneId, "Pixel 8", phoneKey.hash())).isEqualTo(number);
        assertThat(claim(UUID.randomUUID(), "Pixel 8", phoneKey.hash())).isEqualTo("pairing_ended");
        PhoneSecret strangersKey = new PhoneSecrets().newSecret();
        assertThat(claim(phoneId, "Pixel 8", strangersKey.hash())).isEqualTo("pairing_ended");

        phonePairingService.confirm(pairingId);
        assertThat(claim(UUID.randomUUID(), "Pixel 8", phoneKey.hash())).isEqualTo("pairing_ended");
    }

    @Test
    void refusesAnExpiredCodeAndAWrongSecret() throws SQLException {
        String wrongSecret = answerTo(
                "anon",
                "SELECT claim_phone_pairing(?::uuid, 'guessed', ?::uuid, 'Pixel 8', ?)",
                pairingId.toString(),
                phoneId.toString(),
                phoneKey.hash());
        assertThat(wrongSecret).isEqualTo("pairing_ended");

        executeAsSuperuser("UPDATE home_app.phone_pairing SET expires_at = now() - interval '1 second'");

        assertThat(claim(phoneId, "Pixel 8", phoneKey.hash())).isEqualTo("pairing_ended");
        assertThat(phonePairingService.pairing(pairingId).expired()).isTrue();
    }

    @Test
    void refusesAPhoneWithoutANameOrAProperKey() throws SQLException {
        assertThat(claim(phoneId, " \n ", phoneKey.hash())).isEqualTo("wrong_phone");
        assertThat(claim(phoneId, "Pixel 8", "key")).isEqualTo("wrong_phone");
        assertThat(claim(phoneId, "Pixel 8", null)).isEqualTo("wrong_phone");

        assertThat(phonePairingService.pairing(pairingId).waitingPhone()).isNull();
        assertThatThrownBy(() -> phonePairingService.confirm(pairingId))
                .isInstanceOf(PhonePairingNotFoundException.class);
    }

    @Test
    void shortensALongPhoneName() throws SQLException {
        claim(phoneId, "P".repeat(200), phoneKey.hash());

        assertThat(phonePairingService.pairing(pairingId).waitingPhone().name()).hasSize(60);
    }

    @Test
    void doesNotConnectAPhoneThatTheComputerRejected() throws SQLException {
        claim(phoneId, "Pixel 8", phoneKey.hash());

        phonePairingService.cancel(pairingId);

        assertThat(statusWith(phoneKey.value())).isEqualTo("disconnected");
        assertThatThrownBy(() -> phonePairingService.confirm(pairingId))
                .isInstanceOf(PhonePairingNotFoundException.class);
        assertThat(phoneService.phones().phones()).isEmpty();
    }

    @Test
    void stopsTrustingADisconnectedPhone() throws SQLException {
        connectPhone();

        phoneService.disconnect(phoneId);

        assertThat(statusWith(phoneKey.value())).isEqualTo("disconnected");
        assertThat(phoneService.phones().phones()).isEmpty();
    }

    @Test
    void letsAPhoneDisconnectOnlyItself() throws SQLException {
        connectPhone();
        String disconnect = "SELECT disconnect_phone(?::uuid, ?)";

        answerTo("anon", disconnect, phoneId.toString(), "guessed");
        assertThat(statusWith(phoneKey.value())).isEqualTo("connected");

        answerTo("anon", disconnect, phoneId.toString(), phoneKey.value());
        assertThat(statusWith(phoneKey.value())).isEqualTo("disconnected");
    }

    @Test
    void doesNotTrustAPhoneWithAnotherKey() throws SQLException {
        connectPhone();

        assertThat(statusWith("guessed")).isEqualTo("disconnected");
        assertThat(statusWith(phoneKey.hash())).isEqualTo("disconnected");
        assertThat(statusWith(null)).isEqualTo("disconnected");
    }

    @Test
    void asksToConnectThePhoneAgainAMonthAfterItWasConnectedEvenWhenItIsUsed() throws SQLException {
        connectPhone();
        executeAsSuperuser("UPDATE home_app.phone SET connected_at = now() - interval '29 days'");
        assertThat(statusWith(phoneKey.value())).isEqualTo("connected");
        PhoneView phone = phoneService.phones().phones().getFirst();
        Instant tomorrow = Instant.now().plus(Duration.ofDays(1));
        assertThat(phone.disconnectsAt()).isBetween(tomorrow.minusSeconds(60), tomorrow.plusSeconds(60));

        executeAsSuperuser("UPDATE home_app.phone SET connected_at = now() - interval '31 days'");

        assertThat(statusWith(phoneKey.value())).isEqualTo("disconnected");
        assertThat(phoneService.phones().phones()).isEmpty();
    }

    @Test
    void hidesPhonesAndHelpersFromThePublicKey() {
        assertThatThrownBy(() -> answerTo("anon", "SELECT count(*) FROM home_app.phone"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> answerTo("anon", "SELECT home_app.is_connected_phone(gen_random_uuid(), 'x')"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> answerTo("authenticated", "SELECT phone_status(gen_random_uuid(), 'x')"))
                .hasMessageContaining("permission denied");
    }

    @Test
    void protectsEveryTableWithRowLevelSecurity() throws SQLException {
        String unprotected = answerTo(
                OWNER, "SELECT count(*) FROM pg_tables WHERE schemaname IN ('home_app', 'public') AND NOT rowsecurity");

        assertThat(unprotected).isEqualTo("0");
    }
}
