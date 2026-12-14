package com.sladamos.core.phone.application;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class PhonePairingNotFoundException extends RuntimeException {

    public PhonePairingNotFoundException(UUID pairingId) {
        super("There is no phone waiting in the pairing " + pairingId);
    }
}
