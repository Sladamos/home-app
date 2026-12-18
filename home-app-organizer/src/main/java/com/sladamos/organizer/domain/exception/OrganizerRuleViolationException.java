package com.sladamos.organizer.domain.exception;

public class OrganizerRuleViolationException extends RuntimeException {

    private final String messageKey;

    public OrganizerRuleViolationException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
