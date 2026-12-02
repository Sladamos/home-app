package com.sladamos.launcher;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;

public class PortChoice {

    public static final int ANY_FREE_PORT = 0;

    private static final int BACKLOG = 1;

    private final InetAddress address;

    public PortChoice(InetAddress address) {
        this.address = address;
    }

    public int choose(int preferredPort) {
        try (ServerSocket probe = new ServerSocket(preferredPort, BACKLOG, address)) {
            return probe.getLocalPort();
        } catch (IOException portTaken) {
            return ANY_FREE_PORT;
        }
    }
}
