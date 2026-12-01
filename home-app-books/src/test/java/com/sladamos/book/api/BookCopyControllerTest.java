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

    private static final String LENT_TO_ANIA = "{\"status\":\"LENT_TO\",\"person\":\"Ania\",\"since\":\"2026-03-01\"}";

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    @Test
    void shouldLendBookAndTakeItBackWithRepeatableRequests() throws Exception {
        UUID id = bookApiClient.addBook("Lent", ON_SHELF);

        bookApiClient.putJson("/api/books/" + id + "/copy", LENT_TO_ANIA).andExpect(status().isNoContent());
        bookApiClient.putJson("/api/books/" + id + "/copy", LENT_TO_ANIA).andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.copy.person").value("Ania"))
                .andExpect(jsonPath("$.copy.since").value("2026-03-01"));

        bookApiClient.putJson("/api/books/" + id + "/copy", ON_SHELF).andExpect(status().isNoContent());
        bookApiClient.putJson("/api/books/" + id + "/copy", ON_SHELF).andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldBorrowBookGiveItBackAndAcquireIt() throws Exception {
        UUID id = bookApiClient.addBook("Borrowed", WISHLIST);

        bookApiClient
                .putJson(
                        "/api/books/" + id + "/copy",
                        "{\"status\":\"BORROWED_FROM\",\"person\":\"Tomek\",\"since\":\"2026-02-01\"}")
                .andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("BORROWED_FROM"));

        bookApiClient
                .putJson(
                        "/api/books/" + id + "/copy",
                        "{\"status\":\"RETURNED_TO_OWNER\",\"person\":\"Tomek\",\"since\":\"2026-02-20\"}")
                .andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("RETURNED_TO_OWNER"))
                .andExpect(jsonPath("$.copy.since").value("2026-02-20"));

        bookApiClient.putJson("/api/books/" + id + "/copy", ON_SHELF).andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldRefuseUnreachableStateWithUnprocessableProblem() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);

        bookApiClient
                .putJson("/api/books/" + id + "/copy", WISHLIST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.copy.wishlist.notReachable"));
    }

    @Test
    void shouldRejectLendingToNobodyOrInTheFutureOrWithoutStatus() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        bookApiClient
                .putJson("/api/books/" + id + "/copy", "{\"status\":\"LENT_TO\",\"since\":\"2026-03-01\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.person"));
        bookApiClient
                .putJson(
                        "/api/books/" + id + "/copy",
                        "{\"status\":\"LENT_TO\",\"person\":\"Ania\",\"since\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copyDate"));
        bookApiClient
                .putJson("/api/books/" + id + "/copy", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copy"));
    }

    @Test
    void shouldAnswerMissingBookWithNotFound() throws Exception {
        bookApiClient
                .putJson("/api/books/" + UUID.randomUUID() + "/copy", ON_SHELF)
                .andExpect(status().isNotFound());
    }
}
