package com.sladamos.launcher.module.choice;

public class UnavailableModuleException extends RuntimeException {

    public UnavailableModuleException(String moduleId) {
        super("The module " + moduleId + " cannot be installed with this HomeApp");
    }
}
