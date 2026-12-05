package com.sladamos.book.api;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(
        properties = {
            "books.scanner.relay=supabase",
            "books.scanner.project-url=https://abc.supabase.co",
            "books.scanner.publishable-key=sb_publishable_test"
        })
@AutoConfigureMockMvc
@Testcontainers
class BookScannerControllerPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldTellThatThePhoneScannerIsAvailable() throws Exception {
        mockMvc.perform(get("/api/books/scanner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void shouldStartAScanSessionWithAPairingCodeAndEndIt() throws Exception {
        UUID sessionId = UUID.randomUUID();

        mockMvc.perform(put("/api/books/scanner/sessions/" + sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pairingCode", startsWith("data:image/png;base64,")))
                .andExpect(jsonPath("$.expiresAt").exists());
        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expired").value(false))
                .andExpect(jsonPath("$.books").isEmpty());

        mockMvc.perform(delete("/api/books/scanner/sessions/" + sessionId + "/books/9788328708051"))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/books/scanner/sessions/" + sessionId)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("scanner.sessionNotFound"));
    }
}
