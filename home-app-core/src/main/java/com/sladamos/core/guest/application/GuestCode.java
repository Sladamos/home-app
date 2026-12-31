package com.sladamos.core.guest.application;

public record GuestCode(GuestAddress address, String hostName) {

    public GuestCode {
        if (address == null || hostName == null || hostName.isBlank()) {
            throw new GuestRuleViolationException("guests.code");
        }
    }
}
