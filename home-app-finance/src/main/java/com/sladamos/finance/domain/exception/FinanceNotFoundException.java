package com.sladamos.finance.domain.exception;

public class FinanceNotFoundException extends RuntimeException {

    private final String messageKey;

    public FinanceNotFoundException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
