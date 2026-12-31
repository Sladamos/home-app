package com.sladamos.core.guest.application;



public class GuestRuleViolationException extends RuntimeException {

    public GuestRuleViolationException(String code) {
        super(code);
    }
}
