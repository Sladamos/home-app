package com.sladamos.core.module.choice.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ModuleChoiceUnavailableException extends RuntimeException {

    public ModuleChoiceUnavailableException() {
        super("Choosing modules needs HomeApp installed on Windows");
    }
}
