package com.sladamos.book.application.scanner;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class PairingCodeText {

    private static final String PREFIX = "homeapp-scan:1?";

    public String of(RelayAddress relayAddress, UUID sessionId, ScanSecret scanSecret) {
        return PREFIX
                + "url=" + encoded(relayAddress.projectUrl())
                + "&key=" + encoded(relayAddress.publishableKey())
                + "&session=" + sessionId
                + "&secret=" + encoded(scanSecret.value());
    }

    private String encoded(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
