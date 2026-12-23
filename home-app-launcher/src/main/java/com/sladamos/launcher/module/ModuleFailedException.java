package com.sladamos.launcher.module;

public class ModuleFailedException extends RuntimeException {

    private final transient ModulePackage brokenModule;

    public ModuleFailedException(ModulePackage brokenModule, Throwable cause) {
        super("The module " + brokenModule.id() + " " + brokenModule.version().text() + " could not start", cause);
        this.brokenModule = brokenModule;
    }

    public ModulePackage brokenModule() {
        return brokenModule;
    }
}
