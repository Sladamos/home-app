package com.sladamos.core.backup.application;

public class IncompleteBackupException extends RuntimeException {

    private final String moduleId;
    private final IncompleteBackupReason reason;

    public IncompleteBackupException(String moduleId, IncompleteBackupReason reason, Throwable cause) {
        super("The module " + moduleId + " could not be backed up: " + reason, cause);
        this.moduleId = moduleId;
        this.reason = reason;
    }

    public String moduleId() {
        return moduleId;
    }

    public IncompleteBackupReason reason() {
        return reason;
    }
}
