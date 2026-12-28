package com.sladamos.sport.domain.exception;

public class SportServiceUnavailableException extends RuntimeException {

    private final String messageKey;

    public SportServiceUnavailableException(String messageKey, Throwable cause) {
        super(messageKey, cause);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
