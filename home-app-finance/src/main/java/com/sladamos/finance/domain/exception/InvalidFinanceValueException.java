package com.sladamos.finance.domain.exception;

public class InvalidFinanceValueException extends RuntimeException {

    private final String messageKey;

    public InvalidFinanceValueException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
