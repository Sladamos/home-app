package com.sladamos.core.guest.application;

import java.util.regex.Pattern;

public record GuestAddress(String host, int port, String database, String user, String password) {

    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9.-]{1,253}");

    private static final Pattern DATABASE = Pattern.compile("[A-Za-z0-9_-]{1,63}");

    private static final Pattern USER = Pattern.compile("[a-z0-9_.-]{1,120}");

    private static final int HIGHEST_PORT = 65_535;

    public GuestAddress {
        boolean possible = host != null
                && HOST.matcher(host).matches()
                && port > 0
                && port <= HIGHEST_PORT
                && database != null
                && DATABASE.matcher(database).matches()
                && user != null
                && USER.matcher(user).matches()
                && password != null
                && !password.isEmpty();
        if (!possible) {
            throw new GuestRuleViolationException("guests.code");
        }
    }

    @Override
    public String toString() {
        return user + "@" + host + ":" + port + "/" + database;
    }
}
