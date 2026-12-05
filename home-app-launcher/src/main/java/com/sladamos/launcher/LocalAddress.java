package com.sladamos.launcher;

import java.net.URI;
import java.net.URISyntaxException;

public class LocalAddress {

    private static final String HOST = "homeapp.localhost";

    private static final int WEB_PORT = 80;

    private static final int DEFAULT_PORT_OF_SCHEME = -1;

    public URI of(int port) {
        int shownPort = port == WEB_PORT ? DEFAULT_PORT_OF_SCHEME : port;
        try {
            return new URI("http", null, HOST, shownPort, "/", null, null);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Port " + port + " does not make an address", exception);
        }
    }
}
