package com.sladamos.launcher.setup;

import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabaseCheck {

    private static final Logger log = LoggerFactory.getLogger(DatabaseCheck.class);

    private static final String POSTGRES_URL = "jdbc:postgresql://";
    private static final Set<String> WRONG_CREDENTIALS = Set.of("28P01", "28000");
    private static final String CONNECTION_FAILURES = "08";
    private static final String UNKNOWN_SUPABASE_USER = "Tenant or user not found";
    private static final String TIMEOUT_SECONDS = "10";
    private static final int CAUSE_LIMIT = 30;

    public CheckOutcome check(DatabaseSettings databaseSettings) {
        boolean complete = databaseSettings.url().startsWith(POSTGRES_URL)
                && !databaseSettings.username().isBlank()
                && !databaseSettings.password().isEmpty();
        if (!complete) {
            return CheckOutcome.MISSING_SETTINGS;
        }
        Properties connectionProperties = new Properties();
        connectionProperties.setProperty("user", databaseSettings.username());
        connectionProperties.setProperty("password", databaseSettings.password());
        connectionProperties.setProperty("connectTimeout", TIMEOUT_SECONDS);
        connectionProperties.setProperty("loginTimeout", TIMEOUT_SECONDS);
        connectionProperties.setProperty("socketTimeout", TIMEOUT_SECONDS);
        try (Connection connection = DriverManager.getConnection(databaseSettings.url(), connectionProperties);
                Statement statement = connection.createStatement()) {
            statement.execute("SELECT 1");
            return CheckOutcome.CONNECTED;
        } catch (SQLException exception) {
            log.info("Checking the cloud database failed: {}", exception.getMessage());
            return outcomeOf(exception);
        }
    }

    private CheckOutcome outcomeOf(SQLException exception) {
        String state = Optional.ofNullable(exception.getSQLState()).orElse("");
        String message = Optional.ofNullable(exception.getMessage()).orElse("");
        if (WRONG_CREDENTIALS.contains(state)) {
            return CheckOutcome.WRONG_PASSWORD;
        }
        if (message.contains(UNKNOWN_SUPABASE_USER)) {
            return CheckOutcome.UNKNOWN_PROJECT;
        }
        if (hasUnknownHostCause(exception)) {
            return CheckOutcome.SERVER_NOT_FOUND;
        }
        if (state.startsWith(CONNECTION_FAILURES)) {
            return CheckOutcome.DATABASE_UNREACHABLE;
        }
        return CheckOutcome.OTHER_PROBLEM;
    }

    private boolean hasUnknownHostCause(Throwable failure) {
        Throwable cause = failure;
        for (int depth = 0; cause != null && depth < CAUSE_LIMIT; depth++) {
            if (cause.getClass() == UnknownHostException.class) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
