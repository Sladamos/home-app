package com.sladamos.core.module.choice.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class ModuleChangeFailedException extends RuntimeException {

    public ModuleChangeFailedException(String moduleId, Throwable cause) {
        super("The module " + moduleId + " could not be changed", cause);
    }
}
