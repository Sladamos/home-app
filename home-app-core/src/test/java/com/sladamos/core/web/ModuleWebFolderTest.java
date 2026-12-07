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

@SpringBootTest(
        classes = HomeApp.class,
        webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "home-app.web.locations=classpath:/static/,classpath:/module-web/")
@Import(TestModules.class)
class ModuleWebFolderTest {

    private static final int OK = 200;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @AfterEach
    void closeClient() {
        httpClient.close();
    }

    @Test
    void servesTheWebClientOfAModuleFromItsOwnFolder() throws Exception {
        HttpResponse<String> response = get("/finance/budget");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).contains("HomeApp finance client");
    }

    @Test
    void keepsServingTheOtherModules() throws Exception {
        HttpResponse<String> response = get("/books/trash");

        assertThat(response.statusCode()).isEqualTo(OK);
        assertThat(response.body()).contains("HomeApp web client");
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        URI address = URI.create("http://localhost:" + port + path);
        HttpRequest request = HttpRequest.newBuilder(address).GET().build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
