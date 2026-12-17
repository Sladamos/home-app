package com.sladamos.organizer.domain.exception;

public class OrganizerNotFoundException extends RuntimeException {

    private final String messageKey;

    public OrganizerNotFoundException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
