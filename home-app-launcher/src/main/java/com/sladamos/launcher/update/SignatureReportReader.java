package com.sladamos.launcher.update;

import java.util.List;

public class SignatureReportReader {

    private static final String NO_SIGNER = "";

    public SignatureReport read(String output) {
        List<String> lines = output.lines()
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .toList();
        if (lines.isEmpty()) {
            return new SignatureReport(NO_SIGNER, NO_SIGNER);
        }
        String signerThumbprint = lines.size() > 1 ? lines.get(1) : NO_SIGNER;
        return new SignatureReport(lines.getFirst(), signerThumbprint);
    }
}
