package com.sladamos.trips.domain.exception;

public class InvalidTripsValueException extends RuntimeException {

    private final String messageKey;

    public InvalidTripsValueException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
