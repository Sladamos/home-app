package com.sladamos.finance.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.phone.infrastructure.PhoneMigrations;
import com.sladamos.finance.infrastructure.migration.FinanceMigrations;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class AddPhoneExpensePostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";
    private static final String OWNER_PASSWORD = "homeapp-test";
    private static final String PHONE_ID = "6b0f5f0e-2a53-4f0c-9a55-2f1f5d0c7a11";
    private static final String PHONE_KEY = "phone-key";
    private static final String DAY = "2026-12-13";

    private final String expenseId = UUID.randomUUID().toString();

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
                        + " IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO anon, authenticated");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
        PhoneMigrations phoneMigrations = new PhoneMigrations(dataSource);
        phoneMigrations.migrate();
        FinanceMigrations financeMigrations = new FinanceMigrations(dataSource);
        financeMigrations.afterPropertiesSet();
    }

    @BeforeEach
    void connectOnePhone() throws SQLException {
        executeAsSuperuser(
                "DELETE FROM finance.phone_expense",
                "DELETE FROM finance.operation",
                "DELETE FROM home_app.phone",
                "INSERT INTO home_app.phone (id, name, key_hash, last_seen_at) VALUES ('" + PHONE_ID
                        + "', 'Pixel 8', encode(sha256('" + PHONE_KEY + "'), 'hex'), now())");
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
        try (Connection connection = superuserConnection();
                Statement roleStatement = connection.createStatement()) {
            roleStatement.execute("SET ROLE " + role);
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

    private String sendWith(String phoneKey, String text, String day) throws SQLException {
        return answerTo(
                "anon",
                "SELECT add_phone_expense(?::uuid, ?, ?::uuid, ?, ?::date)",
                PHONE_ID,
                phoneKey,
                expenseId,
                text,
                day);
    }

    private String send(String text) throws SQLException {
        return sendWith(PHONE_KEY, text, DAY);
    }

    private String stored(String value) throws SQLException {
        return answerTo(OWNER, "SELECT " + value + " FROM finance.phone_expense");
    }

    @Test
    void keepsWhatAConnectedPhoneWrote() throws SQLException {
        assertThat(send("  kebab 32\ngotówką ")).isEqualTo("added");

        assertThat(stored("id || '|' || written_text || '|' || written_on"))
                .isEqualTo(expenseId + "|kebab 32 gotówką|" + DAY);
    }

    @Test
    void addsTheSameExpenseOnceAlsoAfterItWasApproved() throws SQLException {
        assertThat(send("kebab 32")).isEqualTo("added");
        assertThat(send("kebab 32")).isEqualTo("added");
        assertThat(stored("count(*)")).isEqualTo("1");

        executeAsSuperuser(
                "DELETE FROM finance.phone_expense",
                "INSERT INTO finance.operation (id, type, operation_date, title, description, amount, unexpected, big) VALUES ('"
                        + expenseId + "', 'INCOME', '2026-12-13', 'x', '', 100, FALSE, FALSE)");
        assertThat(send("kebab 32")).isEqualTo("added");
        assertThat(stored("count(*)")).isEqualTo("0");
    }

    @Test
    void refusesAPhoneThatIsNotConnected() throws SQLException {
        assertThat(sendWith("wrong-key", "kebab 32", DAY)).isEqualTo("disconnected");
        assertThat(sendWith(null, "kebab 32", DAY)).isEqualTo("disconnected");

        assertThat(stored("count(*)")).isEqualTo("0");
    }

    @Test
    void refusesAnExpenseThatCannotBeKept() throws SQLException {
        assertThat(send(" \n ")).isEqualTo("wrong_expense");
        assertThat(send(null)).isEqualTo("wrong_expense");
        assertThat(send("k".repeat(301))).isEqualTo("wrong_expense");
        assertThat(sendWith(PHONE_KEY, "kebab 32", null)).isEqualTo("wrong_expense");
        assertThat(stored("count(*)")).isEqualTo("0");

        assertThat(send("k".repeat(300))).isEqualTo("added");
    }

    @Test
    void keepsNoMoreThanThreeHundredWaitingExpenses() throws SQLException {
        executeAsSuperuser("INSERT INTO finance.phone_expense (id, written_text, written_on)"
                + " SELECT gen_random_uuid(), 'kawa 10', '2026-12-13' FROM generate_series(1, 300)");

        assertThat(send("kebab 32")).isEqualTo("too_many");
        assertThat(stored("count(*)")).isEqualTo("300");
    }

    @Test
    void letsOnlyThePublicKeyOfThePhoneCallTheFunctionAndNobodyReadTheTable() {
        assertThatThrownBy(() -> answerTo(
                        "authenticated", "SELECT add_phone_expense(NULL::uuid, NULL, NULL::uuid, NULL, NULL::date)"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> answerTo("anon", "SELECT count(*) FROM finance.phone_expense"))
                .hasMessageContaining("permission denied");
    }

    private String waitingWith(String phoneKey, String part) throws SQLException {
        return answerTo(
                "anon",
                "SELECT coalesce(string_agg(expense ->> " + part + ", ','), '') FROM"
                        + " jsonb_array_elements(waiting_phone_expenses(?::uuid, ?)) AS expense",
                PHONE_ID,
                phoneKey);
    }

    @Test
    void showsAConnectedPhoneWhatWaitsForApprovalOldestFirst() throws SQLException {
        assertThat(waitingWith(PHONE_KEY, "'text'")).isEmpty();
        assertThat(send("kebab 32")).isEqualTo("added");
        answerTo(
                "anon",
                "SELECT add_phone_expense(?::uuid, ?, ?::uuid, ?, ?::date)",
                PHONE_ID,
                PHONE_KEY,
                UUID.randomUUID().toString(),
                "lidl 80",
                "2026-12-14");

        assertThat(waitingWith(PHONE_KEY, "'text'")).isEqualTo("kebab 32,lidl 80");
        assertThat(waitingWith(PHONE_KEY, "'writtenOn'")).isEqualTo(DAY + ",2026-12-14");
        assertThat(waitingWith(PHONE_KEY, "'id'")).startsWith(expenseId + ",");

        executeAsSuperuser("DELETE FROM finance.phone_expense WHERE id = '" + expenseId + "'");
        assertThat(waitingWith(PHONE_KEY, "'text'")).isEqualTo("lidl 80");
    }

    @Test
    void showsNothingToAPhoneThatIsNotConnected() throws SQLException {
        assertThat(send("kebab 32")).isEqualTo("added");

        assertThat(waitingWith("wrong-key", "'text'")).isEmpty();
        assertThat(waitingWith(null, "'text'")).isEmpty();
    }
}
