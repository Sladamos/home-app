package com.sladamos.book.api;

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
class BookCopyControllerTest {

    private static final String ON_SHELF = "{\"status\":\"ON_SHELF\"}";

    private static final String WISHLIST = "{\"status\":\"WISHLIST\"}";

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    @Test
    void shouldLendBookAndTakeItBack() throws Exception {
        UUID id = bookApiClient.addBook("Lent", ON_SHELF);

        bookApiClient
                .action("/api/books/" + id + "/lend", "{\"person\":\"Ania\",\"date\":\"2026-03-01\"}")
                .andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.copy.person").value("Ania"))
                .andExpect(jsonPath("$.copy.since").value("2026-03-01"));

        bookApiClient.action("/api/books/" + id + "/take-back").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldBorrowBookGiveItBackAndAcquireIt() throws Exception {
        UUID id = bookApiClient.addBook("Borrowed", WISHLIST);

        bookApiClient
                .action("/api/books/" + id + "/borrow", "{\"person\":\"Tomek\",\"date\":\"2026-02-01\"}")
                .andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("BORROWED_FROM"));

        bookApiClient
                .action("/api/books/" + id + "/give-back", "{\"date\":\"2026-02-20\"}")
                .andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("RETURNED_TO_OWNER"))
                .andExpect(jsonPath("$.copy.since").value("2026-02-20"));

        bookApiClient.action("/api/books/" + id + "/acquire").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldRefuseForbiddenTransitionWithUnprocessableProblem() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);

        bookApiClient
                .action("/api/books/" + id + "/take-back")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.copy.return.notLent"));
    }

    @Test
    void shouldRejectLendingToNobodyOrInTheFuture() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        bookApiClient
                .action("/api/books/" + id + "/lend", "{\"person\":\" \",\"date\":\"2026-03-01\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.person"));
        bookApiClient
                .action("/api/books/" + id + "/lend", "{\"person\":\"Ania\",\"date\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copyDate"));
    }

    @Test
    void shouldAnswerActionOnMissingBookWithNotFound() throws Exception {
        bookApiClient.action("/api/books/" + UUID.randomUUID() + "/acquire").andExpect(status().isNotFound());
    }
}
