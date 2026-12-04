package com.sladamos.launcher.setup;

public class SetupProblemException extends RuntimeException {

    private final CheckOutcome checkOutcome;

    public SetupProblemException(CheckOutcome checkOutcome) {
        super("Setup problem: " + checkOutcome);
        this.checkOutcome = checkOutcome;
    }

    public CheckOutcome checkOutcome() {
        return checkOutcome;
    }
}
