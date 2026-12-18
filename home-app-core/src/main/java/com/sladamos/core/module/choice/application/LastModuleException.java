package com.sladamos.core.module.choice.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class LastModuleException extends RuntimeException {

    public LastModuleException(String moduleId) {
        super("HomeApp needs at least one module and " + moduleId + " is the only one");
    }
}
