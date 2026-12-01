package com.sladamos.book.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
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
class TrashControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    @Test
    void shouldMoveBookToTrashAndRestoreIt() throws Exception {
        UUID id = bookApiClient.addBook("Trashed", "null");

        mockMvc.perform(put("/api/books/" + id + "/trash")).andExpect(status().isNoContent());
        mockMvc.perform(put("/api/books/" + id + "/trash")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/trash"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(id.toString())))
                .andExpect(jsonPath("$[0].trash.purgeDueAt").exists());
        mockMvc.perform(get("/api/books")).andExpect(jsonPath("$[*].id", not(hasItem(id.toString()))));

        mockMvc.perform(delete("/api/books/" + id + "/trash")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/books/" + id + "/trash")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/books")).andExpect(jsonPath("$[*].id", hasItem(id.toString())));
    }

    @Test
    void shouldEmptyTrash() throws Exception {
        UUID id = bookApiClient.addBook("Gone", "null");
        mockMvc.perform(put("/api/books/" + id + "/trash")).andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/trash")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/trash")).andExpect(jsonPath("$").isEmpty());
        bookApiClient.book(id).andExpect(status().isNotFound());
    }

    @Test
    void shouldAnswerTrashingMissingBookWithNotFound() throws Exception {
        mockMvc.perform(put("/api/books/" + UUID.randomUUID() + "/trash")).andExpect(status().isNotFound());
    }
}
