package com.sladamos.launcher.module.choice;

public class NoModuleChosenException extends RuntimeException {

    public NoModuleChosenException() {
        super("HomeApp needs at least one module");
    }
}
