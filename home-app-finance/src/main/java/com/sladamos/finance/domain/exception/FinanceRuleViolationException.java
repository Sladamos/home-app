package com.sladamos.finance.domain.exception;

public class FinanceRuleViolationException extends RuntimeException {

    private final String messageKey;

    public FinanceRuleViolationException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
