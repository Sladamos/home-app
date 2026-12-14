package com.sladamos.core.phone.application;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class PairingCodeText {

    private static final String PREFIX = "homeapp-phone:1?";

    public String of(RelayAddress relayAddress, PhonePairing phonePairing) {
        return PREFIX
                + "url=" + encoded(relayAddress.projectUrl())
                + "&key=" + encoded(relayAddress.publishableKey())
                + "&pairing=" + phonePairing.pairingId()
                + "&secret=" + encoded(phonePairing.secret().value());
    }

    private String encoded(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
