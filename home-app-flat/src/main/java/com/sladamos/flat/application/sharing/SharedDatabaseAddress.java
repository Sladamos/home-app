package com.sladamos.flat.application.sharing;

import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import java.util.regex.Pattern;

public record SharedDatabaseAddress(String host, int port, String database, String user, String password) {

    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9.-]{1,253}");

    private static final Pattern DATABASE = Pattern.compile("[A-Za-z0-9_-]{1,63}");

    private static final int HIGHEST_PORT = 65_535;

    public SharedDatabaseAddress {
        boolean possible = host != null
                && HOST.matcher(host).matches()
                && port > 0
                && port <= HIGHEST_PORT
                && database != null
                && DATABASE.matcher(database).matches()
                && user != null
                && password != null;
        if (!possible) {
            throw new FlatRuleViolationException("flat.sharing.code");
        }
    }

    @Override
    public String toString() {
        return host + ":" + port + "/" + database;
    }
}
