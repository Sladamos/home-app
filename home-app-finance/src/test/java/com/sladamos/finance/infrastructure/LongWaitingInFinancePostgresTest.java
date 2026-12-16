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
class LongWaitingInFinancePostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";
    private static final String OWNER_PASSWORD = "homeapp-test";
    private static final String PHONE_ID = "6b0f5f0e-2a53-4f0c-9a55-2f1f5d0c7a11";
    private static final String PHONE_KEY = "phone-key";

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
                "DELETE FROM finance.recurring_expense",
                "DELETE FROM finance.recurring_income",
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

    private String longWaitingWith(String phoneKey) throws SQLException {
        return answerTo("anon", "SELECT finance_long_waiting(?::uuid, ?)::text", PHONE_ID, phoneKey);
    }

    private void phoneWroteDaysAgo(int days) throws SQLException {
        executeAsSuperuser("INSERT INTO finance.phone_expense (id, written_text, written_on) VALUES ('"
                + UUID.randomUUID() + "', 'kebab 32', current_date - " + days + ")");
    }

    private void recurringExpenseDueDaysAgo(int days) throws SQLException {
        executeAsSuperuser("INSERT INTO finance.recurring_expense"
                + " (id, title, amount, account_id, kind_id, purpose, first_date, day_of_month, next_date) VALUES ('"
                + UUID.randomUUID() + "', 'Czynsz', 300000, '00000000-0000-4000-8000-000000000002',"
                + " '00000000-0000-4000-8000-000000000102', 'MUST', '2026-01-01', 1, current_date - " + days + ")");
    }

    private void recurringIncomeDueDaysAgo(int days) throws SQLException {
        executeAsSuperuser("INSERT INTO finance.recurring_income"
                + " (id, title, amount, account_id, source, first_date, day_of_month, next_date) VALUES ('"
                + UUID.randomUUID() + "', 'Wypłata', 700000, '00000000-0000-4000-8000-000000000002',"
                + " 'SALARY', '2026-01-01', 10, current_date - " + days + ")");
    }

    @Test
    void countsWhatWaitsOnTheComputerForThreeDaysOrMore() throws SQLException {
        phoneWroteDaysAgo(3);
        phoneWroteDaysAgo(10);
        phoneWroteDaysAgo(2);
        recurringExpenseDueDaysAgo(4);
        recurringIncomeDueDaysAgo(3);
        recurringExpenseDueDaysAgo(1);
        recurringIncomeDueDaysAgo(-5);

        assertThat(longWaitingWith(PHONE_KEY)).isEqualTo("{\"phoneExpenses\": 2, \"recurringMonths\": 2}");
    }

    @Test
    void countsNothingWhenNothingWaitsLong() throws SQLException {
        phoneWroteDaysAgo(0);
        recurringExpenseDueDaysAgo(2);

        assertThat(longWaitingWith(PHONE_KEY)).isEqualTo("{\"phoneExpenses\": 0, \"recurringMonths\": 0}");
    }

    @Test
    void tellsNothingToAPhoneThatIsNotConnected() throws SQLException {
        phoneWroteDaysAgo(5);
        recurringExpenseDueDaysAgo(5);

        assertThat(longWaitingWith("wrong-key")).isEqualTo("{\"phoneExpenses\": 0, \"recurringMonths\": 0}");
    }

    @Test
    void letsThePublicKeyOnlyCountAndNotReadTheRecurringTables() {
        assertThatThrownBy(() -> answerTo("anon", "SELECT count(*) FROM finance.recurring_expense"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> answerTo("anon", "SELECT count(*) FROM finance.recurring_income"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(
                        () -> answerTo("authenticated", "SELECT finance_long_waiting(?::uuid, ?)", PHONE_ID, PHONE_KEY))
                .hasMessageContaining("permission denied");
    }
}
