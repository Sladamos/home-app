package com.sladamos.flat.domain.exception;

public class FlatRuleViolationException extends RuntimeException {

    private final String messageKey;

    public FlatRuleViolationException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
