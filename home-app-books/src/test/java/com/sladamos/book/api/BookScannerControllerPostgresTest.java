package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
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

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void shouldTellHowManyScannedBooksWaitAndKeepTheirSession() throws Exception {
        UUID waitingId = jdbcClient
                .sql("SELECT id FROM scan_session WHERE permanent")
                .query(UUID.class)
                .single();
        jdbcClient
                .sql("INSERT INTO scanned_isbn (session_id, isbn) VALUES (:id, '9788328708051')")
                .param("id", waitingId)
                .update();

        mockMvc.perform(get("/api/books/scanner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.waiting.sessionId").value(waitingId.toString()))
                .andExpect(jsonPath("$.waiting.books").value(1));

        mockMvc.perform(delete("/api/books/scanner/sessions/" + waitingId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/books/scanner/sessions/" + waitingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expired").value(false))
                .andExpect(jsonPath("$.books[0].isbn").value("9788328708051"));
    }

    @Test
    void shouldCountBooksScannedForAPageOpenedBeforeTheUpdate() throws Exception {
        UUID earlierSessionId = UUID.randomUUID();
        mockMvc.perform(put("/api/books/scanner/sessions/" + earlierSessionId)).andExpect(status().isNoContent());
        jdbcClient.sql("DELETE FROM scanned_isbn").update();
        jdbcClient
                .sql("INSERT INTO scanned_isbn (session_id, isbn) VALUES (:id, '9788366575578')")
                .param("id", earlierSessionId)
                .update();

        mockMvc.perform(get("/api/books/scanner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waiting.books").value(1));

        mockMvc.perform(get("/api/books/scanner/sessions/" + earlierSessionId)).andExpect(status().isNotFound());
    }

    @Test
    void shouldStartAScanSessionAndEndIt() throws Exception {
        UUID sessionId = UUID.randomUUID();

        mockMvc.perform(put("/api/books/scanner/sessions/" + sessionId)).andExpect(status().isNoContent());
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

    @Test
    void shouldGivePhotosFromThePhoneAndForgetThem() throws Exception {
        UUID sessionId = UUID.randomUUID();
        byte[] photo = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 7};
        mockMvc.perform(put("/api/books/scanner/sessions/" + sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coverFor\": \"Potop\"}"))
                .andExpect(status().isNoContent());
        jdbcClient
                .sql("INSERT INTO scanned_cover (session_id, isbn, photo) VALUES (:id, '9788308060179', :photo),"
                        + " (:id, NULL, :photo)")
                .param("id", sessionId)
                .param("photo", photo)
                .update();

        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId))
                .andExpect(jsonPath("$.covers.forBook").value(true))
                .andExpect(jsonPath("$.covers.forShelvedBooks[0].isbn").value("9788308060179"));
        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId + "/covers/9788308060179"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(photo));
        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId + "/book-cover"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(photo));

        mockMvc.perform(delete("/api/books/scanner/sessions/" + sessionId + "/books/9788308060179"))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/books/scanner/sessions/" + sessionId + "/book-cover"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId + "/covers/9788308060179"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/scanner/sessions/" + sessionId + "/book-cover"))
                .andExpect(status().isNotFound());
    }
}
