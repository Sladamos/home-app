package com.sladamos.sport.domain.exception;

public class SportRuleViolationException extends RuntimeException {

    private final String messageKey;

    public SportRuleViolationException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
