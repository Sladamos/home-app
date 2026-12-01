package com.sladamos.book.api;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookReadingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    private UUID id;

    @BeforeEach
    void addBook() throws Exception {
        bookApiClient = new BookApiClient(mockMvc);
        id = bookApiClient.addBook("Read", "null");
    }

    @Test
    void shouldStartFinishOnDateAndResetReading() throws Exception {
        bookApiClient.action("/api/books/" + id + "/reading/start").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("READING"));

        bookApiClient
                .action("/api/books/" + id + "/reading/finish", "{\"date\":\"2026-04-02\"}")
                .andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value("2026-04-02"));

        bookApiClient.action("/api/books/" + id + "/reading/reset").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("NOT_READ"));
    }

    @Test
    void shouldFinishWithoutDateWhenNoneIsGiven() throws Exception {
        bookApiClient.action("/api/books/" + id + "/reading/finish").andExpect(status().isNoContent());
        bookApiClient.action("/api/books/" + id + "/reading/reset").andExpect(status().isNoContent());
        bookApiClient
                .action("/api/books/" + id + "/reading/finish", "{\"date\":null}")
                .andExpect(status().isNoContent());

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value(nullValue()));
    }

    @Test
    void shouldRejectFinishingInTheFuture() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        bookApiClient
                .action("/api/books/" + id + "/reading/finish", "{\"date\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.readDate"));
    }

    @Test
    void shouldAnswerMissingBookWithNotFound() throws Exception {
        bookApiClient
                .action("/api/books/" + UUID.randomUUID() + "/reading/start")
                .andExpect(status().isNotFound());
    }
}
