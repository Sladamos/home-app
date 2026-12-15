package com.sladamos.finance.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class FinanceLinkedPictureControllerTest {

    private static final byte[] PICTURE = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

    @Autowired
    private MockMvc mockMvc;

    private HttpServer webServer;

    @BeforeEach
    void startWebServer() throws IOException {
        webServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        webServer.createContext("/logo.png", exchange -> answer(exchange, 200, "image/png", PICTURE));
        webServer.createContext("/moved", exchange -> {
            exchange.getResponseHeaders().add("Location", "/logo.png");
            answer(exchange, 302, "text/plain", new byte[0]);
        });
        webServer.createContext(
                "/page",
                exchange -> answer(exchange, 200, "text/html", "<html></html>".getBytes(StandardCharsets.UTF_8)));
        webServer.createContext("/gone", exchange -> answer(exchange, 404, "text/plain", new byte[0]));
        webServer.start();
    }

    @AfterEach
    void stopWebServer() {
        webServer.stop(0);
    }

    private void answer(com.sun.net.httpserver.HttpExchange exchange, int status, String type, byte[] body)
            throws IOException {
        exchange.getResponseHeaders().add("Content-Type", type);
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    private String address(String path) {
        return "http://127.0.0.1:" + webServer.getAddress().getPort() + path;
    }

    @Test
    void bringsThePictureAtALinkAlsoAfterARedirect() throws Exception {
        mockMvc.perform(get("/api/finance/linked-pictures").param("link", address("/logo.png")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PICTURE));
        mockMvc.perform(get("/api/finance/linked-pictures").param("link", address("/moved")))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PICTURE));
    }

    @Test
    void findsNothingWhereThereIsNoPicture() throws Exception {
        for (String link : new String[] {address("/page"), address("/gone"), "file:///C:/Windows/win.ini", "kebab"}) {
            mockMvc.perform(get("/api/finance/linked-pictures").param("link", link))
                    .andExpect(status().isNotFound());
        }
    }
}
