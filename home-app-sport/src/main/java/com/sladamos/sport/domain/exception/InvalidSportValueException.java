package com.sladamos.sport.domain.exception;

public class InvalidSportValueException extends RuntimeException {

    private final String messageKey;

    public InvalidSportValueException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
