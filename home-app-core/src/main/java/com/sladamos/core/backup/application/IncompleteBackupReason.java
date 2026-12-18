package com.sladamos.core.backup.application;

public enum IncompleteBackupReason {
    FAILED("settings.backup.failed"),
    OUTDATED("settings.backup.outdated");

    private final String messageKey;

    IncompleteBackupReason(String messageKey) {
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
