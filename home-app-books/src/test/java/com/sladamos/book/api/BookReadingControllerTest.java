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

    private static final String FINISHED_ON_APRIL_2 = "{\"status\":\"FINISHED\",\"finishedOn\":\"2026-04-02\"}";

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    private UUID id;

    private String readingPath;

    @BeforeEach
    void addBook() throws Exception {
        bookApiClient = new BookApiClient(mockMvc);
        id = bookApiClient.addBook("Read", "null");
        readingPath = "/api/books/" + id + "/reading";
    }

    @Test
    void shouldStartFinishOnDateAndResetReadingWithRepeatableRequests() throws Exception {
        bookApiClient.putJson(readingPath, "{\"status\":\"READING\"}").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("READING"));

        bookApiClient.putJson(readingPath, FINISHED_ON_APRIL_2).andExpect(status().isNoContent());
        bookApiClient.putJson(readingPath, FINISHED_ON_APRIL_2).andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value("2026-04-02"));

        bookApiClient.putJson(readingPath, "{\"status\":\"NOT_READ\"}").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("NOT_READ"));
    }

    @Test
    void shouldFinishWithoutDateWhenNoneIsGiven() throws Exception {
        bookApiClient.putJson(readingPath, "{\"status\":\"FINISHED\"}").andExpect(status().isNoContent());

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value(nullValue()));
    }

    @Test
    void shouldRejectFinishingInTheFutureOrWithoutStatus() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        bookApiClient
                .putJson(readingPath, "{\"status\":\"FINISHED\",\"finishedOn\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.readDate"));
        bookApiClient
                .putJson(readingPath, "{\"finishedOn\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.reading"));
    }

    @Test
    void shouldAnswerMissingBookWithNotFound() throws Exception {
        bookApiClient
                .putJson("/api/books/" + UUID.randomUUID() + "/reading", "{\"status\":\"READING\"}")
                .andExpect(status().isNotFound());
    }
}
