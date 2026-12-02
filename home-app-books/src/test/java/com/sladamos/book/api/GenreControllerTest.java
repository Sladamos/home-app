package com.sladamos.book.api;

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
class GenreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private UUID addBookWithGenres(String title, String genres) throws Exception {
        return bookApiClient.addBook("{\"title\":\"" + title + "\",\"authors\":[\"Frank Herbert\"],"
                + "\"details\":{\"genres\":[" + genres + "]}}");
    }

    private String genre(String name) {
        return "$[?(@.name == '" + name + "')]";
    }

    @Test
    void shouldKeepTheStoredSpellingWhenAGenreIsTypedDifferently() throws Exception {
        addBookWithGenres("Diuna", "\"Space-Opera\"");
        UUID messiah = addBookWithGenres("Mesjasz Diuny", "\"space opera\",\"SPACE.OPERA\"");

        bookApiClient
                .book(messiah)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.genres.length()").value(1))
                .andExpect(jsonPath("$.details.genres[0]").value("Space-Opera"));
    }

    @Test
    void shouldListGenresWithTheirShelvedBooks() throws Exception {
        addBookWithGenres("Diuna", "\"Hard-SF\"");
        addBookWithGenres("Dzieci Diuny", "\"hard sf\"");
        UUID trashed = addBookWithGenres("Kapitularz Diuną", "\"Hard SF\"");
        mockMvc.perform(put("/api/books/" + trashed + "/trash")).andExpect(status().isNoContent());
        bookApiClient
                .putJson("/api/books/series/" + UUID.randomUUID(), "{\"name\":\"Kroniki\",\"mainGenres\":[\"Saga-X\"]}")
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/books/genres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(genre("Hard-SF") + ".books").value(2))
                .andExpect(jsonPath(genre("Saga-X") + ".books").value(0));
    }
}
