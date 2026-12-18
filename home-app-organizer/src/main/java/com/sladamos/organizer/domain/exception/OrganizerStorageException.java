package com.sladamos.organizer.domain.exception;

public class OrganizerStorageException extends RuntimeException {

    private final String messageKey;

    public OrganizerStorageException(String messageKey, Throwable cause) {
        super(messageKey, cause);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
