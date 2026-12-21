package com.sladamos.flat.infrastructure.connection;

import com.sladamos.flat.application.sharing.GuestLogins;
import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.HexFormat;
import javax.sql.DataSource;
import org.springframework.boot.jdbc.DatabaseDriver;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Always works with the database of this computer, also while flats of the other one are shown. */
@Component
public class PostgresGuestLogins implements GuestLogins {

    private static final String GUEST = "flat_guest";

    private static final String GRANTS = "flat/migration/postgresql/afterMigrate.sql";

    private static final int DEFAULT_PORT = 5432;

    private static final int PASSWORD_BYTES = 24;

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    public PostgresGuestLogins(DataSource dataSource) {
        this.dataSource = dataSource;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public boolean isAvailable() {
        return DatabaseDriver.fromJdbcUrl(ownLogin().url()) == DatabaseDriver.POSTGRESQL;
    }

    @Override
    public boolean isInvited() {
        return isAvailable() && countRoles("rolcanlogin") > 0;
    }

    @Override
    public SharedDatabaseAddress invite() {
        if (!isAvailable()) {
            throw new FlatRuleViolationException("flat.sharing.local");
        }
        String password = newPassword();
        String command = countRoles("TRUE") > 0 ? "ALTER" : "CREATE";
        jdbcTemplate.execute(command + " ROLE " + GUEST + " LOGIN PASSWORD '" + password + "'");
        jdbcTemplate.execute(grants());
        return addressWith(password);
    }

    @Override
    public void takeBack() {
        if (!isInvited()) {
            return;
        }
        jdbcTemplate.execute("ALTER ROLE " + GUEST + " NOLOGIN PASSWORD NULL");
        jdbcTemplate.execute("REVOKE USAGE ON SCHEMA flat FROM " + GUEST);
    }

    private int countRoles(String condition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_roles WHERE rolname = '" + GUEST + "' AND " + condition, Integer.class);
        return count == null ? 0 : count;
    }

    private String newPassword() {
        byte[] random = new byte[PASSWORD_BYTES];
        secureRandom.nextBytes(random);
        return HexFormat.of().formatHex(random);
    }

    private String grants() {
        try {
            return new ClassPathResource(GRANTS, getClass().getClassLoader())
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Behind the pooler of the cloud a login is followed by the name of the project, as in postgres.project. */
    private SharedDatabaseAddress addressWith(String password) {
        OwnLogin ownLogin = ownLogin();
        URI address = URI.create(ownLogin.url().substring("jdbc:".length()));
        int port = address.getPort() < 0 ? DEFAULT_PORT : address.getPort();
        int projectAt = ownLogin.user().indexOf('.');
        String project = projectAt < 0 ? "" : ownLogin.user().substring(projectAt);
        String database = address.getPath().substring(1);
        return new SharedDatabaseAddress(address.getHost(), port, database, GUEST + project, password);
    }

    private OwnLogin ownLogin() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            return new OwnLogin(metaData.getURL(), metaData.getUserName());
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot read the address of the database", exception);
        }
    }
}
