package com.sladamos.launcher;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.List;

public class PortChoice {

    public static final int ANY_FREE_PORT = 0;

    private static final int BACKLOG = 1;

    private final InetAddress address;

    public PortChoice(InetAddress address) {
        this.address = address;
    }

    public int choose(List<Integer> preferredPorts) {
        for (int preferredPort : preferredPorts) {
            if (isFree(preferredPort)) {
                return preferredPort;
            }
        }
        return ANY_FREE_PORT;
    }

    private boolean isFree(int port) {
        try (ServerSocket probe = new ServerSocket(port, BACKLOG, address)) {
            return probe.isBound();
        } catch (IOException portTaken) {
            return false;
        }
    }
}
