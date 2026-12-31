package com.sladamos.core.guest.application;

import java.util.UUID;


public class GuestNotFoundException extends RuntimeException {

    public GuestNotFoundException(UUID guestId) {
        super("There is no guest " + guestId);
    }
}
