package com.sladamos.launcher.update;

public record SignatureReport(String status, String signerThumbprint) {

    private static final String VALID = "Valid";

    public boolean isSignedBy(String expectedThumbprint) {
        return VALID.equals(status) && expectedThumbprint.equalsIgnoreCase(signerThumbprint);
    }
}
