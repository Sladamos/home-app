package com.sladamos.book.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;

public class LookupStubServer {

    public static final String FAILING_ISBN = "9780306406157";

    private final HttpServer server;

    private static final String SAMPLE_COVER = "cover-9788375780598.jpg";

    public LookupStubServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        server.createContext(
                "/bn",
                exchange -> answer(
                        exchange, nationalLibraryFile(exchange.getRequestURI().getPath(), queryOf(exchange))));
        server.createContext("/loc", exchange -> answer(exchange, libraryOfCongressFile(queryOf(exchange))));
        server.createContext("/eisbn", exchange -> answer(exchange, eIsbnFile(queryOf(exchange))));
        server.createContext(
                "/openlibrary",
                exchange -> answer(
                        exchange, openLibraryFile(exchange.getRequestURI().getPath(), queryOf(exchange))));
        server.createContext(
                "/ia",
                exchange -> answer(
                        exchange, internetArchiveFile(exchange.getRequestURI().getPath(), queryOf(exchange))));
        server.createContext("/elibri", exchange -> answer(exchange, Optional.of(SAMPLE_COVER)));
        server.createContext(
                "/covers",
                exchange -> answer(exchange, coverFile(exchange.getRequestURI().getPath())));
        server.createContext("/wikidata", exchange -> answer(exchange, wikidataFile(queryOf(exchange))));
        server.start();
    }

    public String url(String context) {
        return "http://localhost:" + server.getAddress().getPort() + "/" + context;
    }

    private String queryOf(HttpExchange exchange) {
        String query = exchange.getRequestURI().getRawQuery();
        return query == null ? "" : URLDecoder.decode(query, StandardCharsets.UTF_8);
    }

    private Optional<String> nationalLibraryFile(String path, String query) {
        if (query.contains(FAILING_ISBN)) {
            return Optional.of("FAIL");
        }
        if (query.contains("title=")) {
            return Optional.of(query.contains("title=Zostań") ? "bn-search-zostan.json" : "bn-nothing.json");
        }
        String catalogue = path.contains("/networks/") ? "bn-networks-" : "bn-";
        return Optional.of(existing(catalogue + isbnIn(query) + ".json").orElse("bn-nothing.json"));
    }

    private Optional<String> libraryOfCongressFile(String query) {
        return Optional.of(existing("loc-" + isbnIn(query) + ".xml").orElse("loc-nothing.xml"));
    }

    private Optional<String> internetArchiveFile(String path, String query) {
        if (path.endsWith("/advancedsearch.php")) {
            return Optional.of(query.contains("title:(Potop)") ? "ia-search-potop.json" : "ia-nothing.json");
        }
        return Optional.of(SAMPLE_COVER);
    }

    private Optional<String> eIsbnFile(String query) {
        return Optional.of(existing("eisbn-" + isbnIn(query) + ".xml").orElse("eisbn-empty.xml"));
    }

    private Optional<String> openLibraryFile(String path, String query) {
        if (path.endsWith("/search.json")) {
            if (query.contains("title=Zostań")) {
                return Optional.of("ol-search-zostan.json");
            }
            return Optional.of(query.contains("title=Folwark") ? "ol-search-folwark.json" : "ol-nothing.json");
        }
        if (query.contains("jscmd=details")) {
            return Optional.of(existing("ol-details-" + isbnIn(query) + ".json").orElse("ol-nothing.json"));
        }
        return Optional.of(existing("ol-" + isbnIn(query) + ".json").orElse("ol-nothing.json"));
    }

    private Optional<String> coverFile(String path) {
        if (path.contains("/b/id/")) {
            return Optional.of(SAMPLE_COVER);
        }
        String isbn = path.replaceAll("^.*/", "").replaceAll("-L\\.jpg$", "");
        return existing("cover-" + isbn + ".jpg");
    }

    private Optional<String> wikidataFile(String query) {
        if (query.contains("\"978-83-7578-059-8\"")) {
            return Optional.of("wikidata-edition.json");
        }
        if (query.contains("wd:Q110944992")) {
            return Optional.of("wikidata-details.json");
        }
        if (query.contains("\"978-83-241-4220-0\"")) {
            return Optional.of("wikidata-edition-niezgodna.json");
        }
        if (query.contains("wd:Q115223857")) {
            return Optional.of("wikidata-details-niezgodna.json");
        }
        return Optional.of("wikidata-nothing.json");
    }

    private String isbnIn(String query) {
        return query.replaceAll("^.*?(\\d{13}|\\d{9}[\\dX]).*$", "$1");
    }

    private Optional<String> existing(String file) {
        return new ClassPathResource("lookup/" + file).exists() ? Optional.of(file) : Optional.empty();
    }

    private void answer(HttpExchange exchange, Optional<String> file) throws IOException {
        if (file.filter("FAIL"::equals).isPresent()) {
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
            return;
        }
        if (file.isEmpty()) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        byte[] body;
        try (InputStream input = new ClassPathResource("lookup/" + file.get()).getInputStream()) {
            body = input.readAllBytes();
        }
        if (file.get().endsWith(".xml")) {
            String text = new String(body, StandardCharsets.UTF_8).replace("{{stub}}", url("").replaceAll("/$", ""));
            body = text.getBytes(StandardCharsets.UTF_8);
        }
        exchange.getResponseHeaders().add("Content-Type", contentTypeOf(file.get()));
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    private String contentTypeOf(String file) {
        if (file.endsWith(".jpg")) {
            return "image/jpeg";
        }
        return file.endsWith(".xml") ? "application/xml" : "application/json";
    }
}
