package com.sladamos.launcher.setup;

public enum CheckOutcome {
    CONNECTED,
    MISSING_SETTINGS,
    WRONG_CONNECTION_STRING,
    WRONG_PASSWORD,
    UNKNOWN_PROJECT,
    SERVER_NOT_FOUND,
    DATABASE_UNREACHABLE,
    WRONG_BUCKET,
    WRONG_KEYS,
    STORAGE_UNREACHABLE,
    NOT_CONFIG_FILES,
    NO_CLOUD_PROFILE,
    OTHER_PROBLEM;

    public boolean connected() {
        return this == CONNECTED;
    }
}
