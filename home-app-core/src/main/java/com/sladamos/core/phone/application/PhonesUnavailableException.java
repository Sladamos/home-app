package com.sladamos.core.phone.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class PhonesUnavailableException extends RuntimeException {

    public PhonesUnavailableException() {
        super("Phones need HomeApp connected to the cloud database");
    }
}
