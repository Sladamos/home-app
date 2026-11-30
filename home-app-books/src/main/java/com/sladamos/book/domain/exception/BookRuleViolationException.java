package com.sladamos.book.domain.exception;

public class BookRuleViolationException extends RuntimeException {

    private final String messageKey;

    public BookRuleViolationException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
