package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestLogins;
import com.sladamos.core.guest.application.GuestRuleViolationException;
import java.net.URI;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.jdbc.DatabaseDriver;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

public class PostgresGuestLogins implements GuestLogins {

    private static final Logger log = LoggerFactory.getLogger(PostgresGuestLogins.class);

    private static final Pattern ROLE = Pattern.compile("[a-z][a-z0-9_]{0,62}");

    private static final int DEFAULT_PORT = 5432;

    private static final int PASSWORD_BYTES = 24;

    private static final int MOST_CONNECTIONS = 4;

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    public PostgresGuestLogins(DataSource dataSource) {
        this.dataSource = dataSource;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public boolean isAvailable() {
        OwnLogin ownLogin = ownLogin();
        return DatabaseDriver.fromJdbcUrl(ownLogin.url()) == DatabaseDriver.POSTGRESQL;
    }

    @Override
    public String open(String login) {
        String role = checked(login);
        String password = randomPassword();
        Integer existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_roles WHERE rolname = ?", Integer.class, role);
        String command = existing != null && existing > 0 ? "ALTER" : "CREATE";
        jdbcTemplate.execute(command + " ROLE " + role + " LOGIN INHERIT NOCREATEDB NOCREATEROLE CONNECTION LIMIT "
                + MOST_CONNECTIONS + " PASSWORD '" + password + "'");
        return password;
    }

    @Override
    public String newPassword(String login) {
        String password = randomPassword();
        jdbcTemplate.execute("ALTER ROLE " + checked(login) + " PASSWORD '" + password + "'");
        return password;
    }

    @Override
    public void block(String login) {
        jdbcTemplate.execute("ALTER ROLE " + checked(login) + " NOLOGIN");
        endSessionsOf(login);
    }

    @Override
    public void unblock(String login) {
        jdbcTemplate.execute("ALTER ROLE " + checked(login) + " LOGIN");
    }

    @Override
    public void share(String login, String role) {
        jdbcTemplate.execute("GRANT " + checked(role) + " TO " + checked(login));
    }

    @Override
    public void unshare(String login, String role) {
        jdbcTemplate.execute("REVOKE " + checked(role) + " FROM " + checked(login));
    }

    @Override
    public void close(String login) {
        String role = checked(login);
        endSessionsOf(role);
        jdbcTemplate.execute("DROP ROLE IF EXISTS " + role);
    }

    /** Behind the pooler of the cloud a login is followed by the name of the project, as in postgres.project. */
    @Override
    public GuestAddress addressOf(String login, String password) {
        OwnLogin ownLogin = ownLogin();
        URI address = URI.create(ownLogin.url().substring("jdbc:".length()));
        int port = address.getPort() < 0 ? DEFAULT_PORT : address.getPort();
        int projectAt = ownLogin.user().indexOf('.');
        String project = projectAt < 0 ? "" : ownLogin.user().substring(projectAt);
        String database = address.getPath().substring(1);
        return new GuestAddress(address.getHost(), port, database, checked(login) + project, password);
    }

    /** Ends what is open at once; without the right to end it, the guest is out at the next connection. */
    private void endSessionsOf(String login) {
        try {
            jdbcTemplate.queryForList(
                    "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE usename = ?", checked(login));
        } catch (DataAccessException exception) {
            log.info("Open sessions of a guest stay until they end: {}", exception.getMessage());
        }
    }

    private String checked(String role) {
        if (role == null || !ROLE.matcher(role).matches()) {
            throw new GuestRuleViolationException("guests.login");
        }
        return role;
    }

    private String randomPassword() {
        byte[] random = new byte[PASSWORD_BYTES];
        secureRandom.nextBytes(random);
        return HexFormat.of().formatHex(random);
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
