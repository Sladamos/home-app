package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.games.lol.LolServer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FakeGameServer {

    private final Map<String, String> answers = new HashMap<>();
    private final Map<String, Integer> statuses = new HashMap<>();
    private final List<String> questions = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();
    private final HttpServer server;
    private String retryAfter;

    public FakeGameServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::answer);
        server.start();
    }

    public GameWebProperties properties(Path directory) {
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        return new GameWebProperties(
                Duration.ofSeconds(2),
                URI.create(base + "/steam"),
                URI.create(base + "/leetify"),
                URI.create(base + "/europe"),
                Map.of(LolServer.EUNE, URI.create(base + "/eun1"), LolServer.EUW, URI.create(base + "/euw1")),
                URI.create(base + "/ddragon"),
                base + "/crests/{tier}.svg",
                directory);
    }

    public void answer(String pathAndQuery, String body) {
        answers.put(pathAndQuery, body);
        statuses.put(pathAndQuery, 200);
    }

    public void fail(String pathAndQuery, int status) {
        answers.put(pathAndQuery, "{}");
        statuses.put(pathAndQuery, status);
    }

    public void waitFor(String seconds) {
        retryAfter = seconds;
    }

    public List<String> questions() {
        return questions;
    }

    public List<String> keys() {
        return keys;
    }

    public void stop() {
        server.stop(0);
    }

    private void answer(HttpExchange exchange) throws IOException {
        URI address = exchange.getRequestURI();
        String asked = address.getRawPath() + (address.getRawQuery() == null ? "" : "?" + address.getRawQuery());
        questions.add(asked);
        String riotKey = exchange.getRequestHeaders().getFirst("X-Riot-Token");
        String leetifyKey = exchange.getRequestHeaders().getFirst("_leetify_key");
        keys.add(riotKey != null ? riotKey : leetifyKey != null ? leetifyKey : "");
        String body = answers.getOrDefault(asked, "{}");
        int status = statuses.getOrDefault(asked, 404);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        if (retryAfter != null && status == 429) {
            exchange.getResponseHeaders().add("Retry-After", retryAfter);
        }
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
