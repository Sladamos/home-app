package com.sladamos.book.api;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class BookTrashControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    @Test
    void shouldListTrashedBooksWithPurgeDate() throws Exception {
        UUID id = bookApiClient.addBook("Trashed", "null");
        mockMvc.perform(put("/api/books/" + id + "/trash")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/trash"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(id.toString())))
                .andExpect(jsonPath("$[0].trash.purgeDueAt").exists());
    }

    @Test
    void shouldListTrashedBooksWithTheirCover() throws Exception {
        UUID id = bookApiClient.addBook("Covered", "null");
        UUID coverId = bookApiClient.uploadCover(id);
        mockMvc.perform(put("/api/books/" + id + "/trash")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/trash"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].cover.coverId", hasItem(coverId.toString())));
    }

    @Test
    void shouldEmptyTrash() throws Exception {
        UUID id = bookApiClient.addBook("Gone", "null");
        mockMvc.perform(put("/api/books/" + id + "/trash")).andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/books/trash")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/trash")).andExpect(jsonPath("$").isEmpty());
        bookApiClient.book(id).andExpect(status().isNotFound());
    }
}
