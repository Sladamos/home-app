package com.sladamos.book.domain;

public class InvalidValueException extends RuntimeException {

    private final String messageKey;

    public InvalidValueException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
