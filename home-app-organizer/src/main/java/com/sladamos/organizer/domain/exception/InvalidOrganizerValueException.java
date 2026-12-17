package com.sladamos.organizer.domain.exception;

public class InvalidOrganizerValueException extends RuntimeException {

    private final String messageKey;

    public InvalidOrganizerValueException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
