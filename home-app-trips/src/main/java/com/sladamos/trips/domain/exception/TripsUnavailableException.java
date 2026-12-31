package com.sladamos.trips.domain.exception;

public class TripsUnavailableException extends RuntimeException {

    private final String messageKey;

    public TripsUnavailableException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
