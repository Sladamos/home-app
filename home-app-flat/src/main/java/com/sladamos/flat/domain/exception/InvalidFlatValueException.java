package com.sladamos.flat.domain.exception;

public class InvalidFlatValueException extends RuntimeException {

    private final String messageKey;

    public InvalidFlatValueException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
