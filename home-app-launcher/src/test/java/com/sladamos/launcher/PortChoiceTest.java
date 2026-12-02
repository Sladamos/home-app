package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;

class PortChoiceTest {

    private final InetAddress loopback = InetAddress.getLoopbackAddress();
    private final PortChoice portChoice = new PortChoice(loopback);

    @Test
    void keepsThePreferredPortWhenItIsFree() throws IOException {
        int freePort = freePort();

        int chosenPort = portChoice.choose(freePort);

        assertThat(chosenPort).isEqualTo(freePort);
    }

    @Test
    void asksForAnyFreePortWhenThePreferredOneIsTaken() throws IOException {
        try (ServerSocket otherProgram = new ServerSocket(0, 1, loopback)) {
            int chosenPort = portChoice.choose(otherProgram.getLocalPort());

            assertThat(chosenPort).isEqualTo(PortChoice.ANY_FREE_PORT);
        }
    }

    private int freePort() throws IOException {
        try (ServerSocket probe = new ServerSocket(0, 1, loopback)) {
            return probe.getLocalPort();
        }
    }
}
