package com.sladamos.trips.domain.exception;

public class TripsNotFoundException extends RuntimeException {

    private final String messageKey;

    public TripsNotFoundException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
