package com.sladamos.organizer.infrastructure.manual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.equipment.ManualContent;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WebManualDownloadTest {

    private static final byte[] PDF = "%PDF-1.7 instrukcja".getBytes(StandardCharsets.US_ASCII);

    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private ManualLink link(String path) {
        return new ManualLink("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private WebManualDownload download(boolean allowLocalLinks) {
        Duration answer = Duration.ofSeconds(5);
        Duration wholeFile = Duration.ofMillis(600);
        return new WebManualDownload(new ManualDownloadProperties(answer, wholeFile, allowLocalLinks));
    }

    private void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    @Test
    void followsRedirects() {
        server.createContext("/old", exchange -> redirect(exchange, "/new.pdf"));
        server.createContext("/new.pdf", exchange -> {
            exchange.sendResponseHeaders(200, PDF.length);
            exchange.getResponseBody().write(PDF);
            exchange.close();
        });

        ManualContent content = download(true).download(link("/old"));

        assertThat(content.bytes()).isEqualTo(PDF);
    }

    @Test
    void stopsRedirectsThatNeverEnd() {
        server.createContext("/loop", exchange -> redirect(exchange, "/loop"));

        assertThatThrownBy(() -> download(true).download(link("/loop"))).hasMessage("organizer.manual.unreachable");
    }

    @Test
    void givesUpWhenTheFileStopsComing() {
        server.createContext("/slow.pdf", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write(PDF);
            exchange.getResponseBody().flush();
        });

        assertThatThrownBy(() -> download(true).download(link("/slow.pdf")))
                .hasMessage("organizer.manual.unreachable");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://127.0.0.1:1/a.pdf",
                "http://localhost/a.pdf",
                "http://192.168.1.1/a.pdf",
                "http://10.0.0.1/a.pdf",
                "http://[::1]/a.pdf"
            })
    void neverAsksAddressesInsideTheHomeNetwork(String link) {
        assertThatThrownBy(() -> download(false).download(new ManualLink(link)))
                .hasMessage("organizer.manual.unreachable");
    }
}
