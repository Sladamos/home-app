package com.sladamos.launcher.update;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StubServer implements AutoCloseable {

    private static final int NOT_FOUND = 404;

    private final HttpServer httpServer;
    private final Map<String, StubAnswer> answers = new ConcurrentHashMap<>();

    public StubServer() {
        try {
            InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
            httpServer = HttpServer.create(address, 0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        httpServer.createContext("/", this::answer);
        httpServer.start();
    }

    public URI answering(String path, StubAnswer stubAnswer) {
        answers.put(path, stubAnswer);
        int port = httpServer.getAddress().getPort();
        return URI.create("http://127.0.0.1:" + port + path);
    }

    @Override
    public void close() {
        httpServer.stop(0);
    }

    private void answer(HttpExchange exchange) throws IOException {
        StubAnswer stubAnswer = answers.get(exchange.getRequestURI().getPath());
        int status = stubAnswer == null ? NOT_FOUND : stubAnswer.status();
        byte[] body = stubAnswer == null ? new byte[0] : stubAnswer.body();
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    public record StubAnswer(int status, byte[] body) {}
}
