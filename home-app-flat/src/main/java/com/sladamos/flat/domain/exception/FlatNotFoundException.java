package com.sladamos.flat.domain.exception;

public class FlatNotFoundException extends RuntimeException {

    private final String messageKey;

    public FlatNotFoundException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
