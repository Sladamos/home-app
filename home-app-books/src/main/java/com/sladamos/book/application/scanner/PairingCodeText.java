package com.sladamos.book.application.scanner;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class PairingCodeText {

    private static final String PREFIX = "homeapp-scan:1?";

    public String of(RelayAddress relayAddress, ScanPairing scanPairing) {
        String coverFor =
                scanPairing.coverFor().map(title -> "&cover=" + encoded(title)).orElse("");
        return PREFIX
                + "url=" + encoded(relayAddress.projectUrl())
                + "&key=" + encoded(relayAddress.publishableKey())
                + "&session=" + scanPairing.sessionId()
                + "&secret=" + encoded(scanPairing.scanSecret().value())
                + coverFor;
    }

    private String encoded(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
