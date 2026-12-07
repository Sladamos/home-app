package com.sladamos.core.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.core.TestModules;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

@SpringBootTest(classes = HomeApp.class, webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestModules.class)
class SinglePageTest {

    private static final String WEB_CLIENT = "HomeApp web client";
    private static final int OK = 200;
    private static final int FOUND = 302;
    private static final int NOT_FOUND = 404;
    private static final String CHECK_FOR_NEWER_VERSION = "no-cache";
    private static final String KEPT_SINCE_BEFORE_THE_UPDATE = "Sat, 05 Dec 2099 12:00:00 GMT";

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @AfterEach
    void closeClient() {
        httpClient.close();
    }

    @Test
    void sendsTheRootAddressToTheFirstModule() throws Exception {
        HttpResponse<String> response = get("/");

        assertThat(response.statusCode()).isEqualTo(FOUND);
        assertThat(response.headers().firstValue("Location"))
                .hasValueSatisfying(address -> assertThat(address).endsWith("/books/"));
    }

    @Test
    void servesTheWebClientOfAModuleAtItsAddress() throws Exception {
        HttpResponse<String> response = get("/books/");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).contains(WEB_CLIENT);
    }

    @Test
    void servesTheWebClientForPagesOpenedDirectly() throws Exception {
        HttpResponse<String> response = get("/books/trash");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).contains(WEB_CLIENT);
    }

    @Test
    void servesFilesOfTheWebClient() throws Exception {
        HttpResponse<String> response = get("/books/main.js");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).doesNotContain(WEB_CLIENT);
    }

    @Test
    void asksTheBrowserToCheckForANewerPageAfterAnUpdate() throws Exception {
        HttpResponse<String> response = get("/books");

        assertThat(response.headers().firstValue("Cache-Control")).hasValue(CHECK_FOR_NEWER_VERSION);
    }

    @Test
    void asksTheBrowserToCheckForNewerFilesAfterAnUpdate() throws Exception {
        HttpResponse<String> response = get("/books/main.js");

        assertThat(response.headers().firstValue("Cache-Control")).hasValue(CHECK_FOR_NEWER_VERSION);
    }

    @Test
    void givesTheCurrentPageToABrowserThatKeptThePageOfAnOlderVersion() throws Exception {
        HttpResponse<String> response = getKeptSinceBeforeTheUpdate("/books/");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).contains(WEB_CLIENT);
    }

    @Test
    void givesTheCurrentFilesToABrowserThatKeptTheFilesOfAnOlderVersion() throws Exception {
        HttpResponse<String> response = getKeptSinceBeforeTheUpdate("/books/main.js");

        assertThat(response.statusCode()).isEqualTo(OK);
    }

    @Test
    void keepsTheApiWorking() throws Exception {
        HttpResponse<String> response = get("/api/core/modules");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).doesNotContain(WEB_CLIENT);
    }

    @Test
    void answersNotFoundForUnknownApiAddressesInsteadOfThePage() throws Exception {
        HttpResponse<String> response = get("/api/unknown");

        assertThat(response.statusCode()).isEqualTo(NOT_FOUND);
    }

    @Test
    void answersNotFoundForPagesOutsideAnyModule() throws Exception {
        HttpResponse<String> response = get("/nothing-here");

        assertThat(response.statusCode()).isEqualTo(NOT_FOUND);
    }

    @Test
    void answersNotFoundForMissingFiles() throws Exception {
        HttpResponse<String> response = get("/books/missing-chunk.js");

        assertThat(response.statusCode()).isEqualTo(NOT_FOUND);
    }

    private HttpResponse<String> getKeptSinceBeforeTheUpdate(String path) throws IOException, InterruptedException {
        URI address = URI.create("http://localhost:" + port + path);
        HttpRequest request = HttpRequest.newBuilder(address)
                .header("If-Modified-Since", KEPT_SINCE_BEFORE_THE_UPDATE)
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        URI address = URI.create("http://localhost:" + port + path);
        HttpRequest request = HttpRequest.newBuilder(address).GET().build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
