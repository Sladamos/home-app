package com.sladamos.launcher.setup;

import java.util.List;
import java.util.Optional;

public class ConnectionStringReader {

    private static final List<String> SCHEMES = List.of("postgresql://", "postgres://");
    private static final String JDBC_SCHEME = "jdbc:postgresql://";
    private static final String PASSWORD_PLACEHOLDER = "[YOUR-PASSWORD]";
    private static final List<RequiredParameter> REQUIRED_PARAMETERS =
            List.of(new RequiredParameter("sslmode", "require"), new RequiredParameter("prepareThreshold", "0"));

    public Optional<DatabaseSettings> read(String connectionString, String password) {
        String trimmed = connectionString.strip();
        Optional<String> scheme = SCHEMES.stream().filter(trimmed::startsWith).findFirst();
        if (scheme.isEmpty()) {
            return Optional.empty();
        }
        String rest = trimmed.substring(scheme.get().length());
        int at = rest.lastIndexOf('@');
        if (at <= 0 || at == rest.length() - 1) {
            return Optional.empty();
        }
        String credentials = rest.substring(0, at);
        String address = rest.substring(at + 1);
        int colon = credentials.indexOf(':');
        String username = colon < 0 ? credentials : credentials.substring(0, colon);
        String writtenPassword = colon < 0 ? "" : credentials.substring(colon + 1);
        String chosenPassword = password.isEmpty() || password.isBlank() ? writtenPassword : password;
        if (username.isBlank() || chosenPassword.isEmpty() || chosenPassword.equals(PASSWORD_PLACEHOLDER)) {
            return Optional.empty();
        }
        return Optional.of(
                new DatabaseSettings(JDBC_SCHEME + withRequiredParameters(address), username, chosenPassword));
    }

    private String withRequiredParameters(String address) {
        String completed = address;
        for (RequiredParameter parameter : REQUIRED_PARAMETERS) {
            completed = parameter.addedTo(completed);
        }
        return completed;
    }
}
