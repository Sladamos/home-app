package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.lookup.FoundCover;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LinkedImageRedirectsTest {

    private static final byte[] PICTURE = new byte[2000];

    private final List<String> askedPaths = new CopyOnWriteArrayList<>();
    private final LinkGuard onlyPublic = uri -> uri.getPath().startsWith("/public");
    private HttpServer server;
    private LookupHttpClient lookupHttpClient;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::answer);
        server.start();
        LookupProperties lookupProperties =
                new LookupProperties("", "", "", "", "", "", "", Duration.ofSeconds(5), Duration.ZERO, false);
        lookupHttpClient =
                new LookupHttpClient(lookupProperties, Clock.systemUTC(), new HostRestPeriods(Clock.systemUTC()));
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        askedPaths.add(path);
        switch (path) {
            case "/public/to-private" -> redirect(exchange, "/private/router.jpg");
            case "/public/to-public" -> redirect(exchange, "/public/cover.png");
            case "/public/loop" -> redirect(exchange, "/public/loop");
            default -> picture(exchange);
        }
    }

    private void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private void picture(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "image/png");
        exchange.sendResponseHeaders(200, PICTURE.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(PICTURE);
        }
    }

    private URI link(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    @Test
    void doesNotFollowARedirectToAnAddressThatIsNotAllowed() {
        Optional<FoundCover> cover = lookupHttpClient.linkedImage(link("/public/to-private"), onlyPublic);

        assertThat(cover).isEmpty();
        assertThat(askedPaths).containsExactly("/public/to-private");
    }

    @Test
    void followsARedirectToAnAllowedAddress() {
        Optional<FoundCover> cover = lookupHttpClient.linkedImage(link("/public/to-public"), onlyPublic);

        assertThat(cover).map(FoundCover::contentType).contains("image/png");
        assertThat(askedPaths).containsExactly("/public/to-public", "/public/cover.png");
    }

    @Test
    void givesUpOnEndlessRedirects() {
        Optional<FoundCover> cover = lookupHttpClient.linkedImage(link("/public/loop"), onlyPublic);

        assertThat(cover).isEmpty();
        assertThat(askedPaths).hasSize(6);
    }
}
