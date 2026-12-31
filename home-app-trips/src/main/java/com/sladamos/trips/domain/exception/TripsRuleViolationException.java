package com.sladamos.trips.domain.exception;

public class TripsRuleViolationException extends RuntimeException {

    private final String messageKey;

    public TripsRuleViolationException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
