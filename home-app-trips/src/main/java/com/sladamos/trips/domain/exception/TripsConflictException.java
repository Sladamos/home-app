package com.sladamos.trips.domain.exception;

public class TripsConflictException extends RuntimeException {

    private final String messageKey;

    public TripsConflictException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
