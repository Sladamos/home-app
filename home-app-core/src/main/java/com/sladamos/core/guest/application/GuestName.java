package com.sladamos.core.guest.application;

public record GuestName(String value) {

    private static final int LONGEST = 40;

    public GuestName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > LONGEST) {
            throw new GuestRuleViolationException("guests.name");
        }
    }
}
