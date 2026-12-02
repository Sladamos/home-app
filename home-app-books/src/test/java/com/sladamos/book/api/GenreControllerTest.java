package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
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

    private UUID idOf(String name) throws Exception {
        String body = mockMvc.perform(get("/api/books/genres"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<String> ids = JsonPath.read(body, genre(name) + ".id");
        return UUID.fromString(ids.getFirst());
    }

    private ResultActions rename(UUID id, String name) throws Exception {
        return mockMvc.perform(patch("/api/books/genres/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"));
    }

    private ResultActions merge(UUID id, UUID into) throws Exception {
        return mockMvc.perform(put("/api/books/genres/" + id + "/merged-into/" + into));
    }

    @Test
    void shouldRenameAGenreInEveryBook() throws Exception {
        UUID first = addBookWithGenres("Morderstwo w Orient Expressie", "\"Kryminal\"");
        UUID second = addBookWithGenres("Dziesięciu Murzynków", "\"kryminał\"");

        rename(idOf("Kryminal"), " Kryminał ").andExpect(status().isNoContent());

        bookApiClient.book(first).andExpect(jsonPath("$.details.genres[0]").value("Kryminał"));
        bookApiClient.book(second).andExpect(jsonPath("$.details.genres[0]").value("Kryminał"));
    }

    @Test
    void shouldRefuseANameOfAnotherGenre() throws Exception {
        addBookWithGenres("Lśnienie", "\"Horror\",\"Thriller\"");

        rename(idOf("Thriller"), "HORROR")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.genre.nameTaken"));
        rename(idOf("Thriller"), " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.genre"));
        rename(UUID.randomUUID(), "Groza").andExpect(status().isNotFound());
    }

    @Test
    void shouldMergeAGenreIntoAnotherInBooksAndSeriesOnce() throws Exception {
        UUID typo = addBookWithGenres("Pies Baskerville'ów", "\"Krymnał\"");
        UUID both = addBookWithGenres("Studium w szkarłacie", "\"Krymnał\",\"Kryminał\"");
        UUID series = UUID.randomUUID();
        bookApiClient
                .putJson("/api/books/series/" + series, "{\"name\":\"Sherlock\",\"mainGenres\":[\"Krymnał\"]}")
                .andExpect(status().isCreated());
        UUID source = idOf("Krymnał");
        UUID target = idOf("Kryminał");

        merge(source, target).andExpect(status().isNoContent());
        merge(source, target).andExpect(status().isNoContent());

        bookApiClient.book(typo).andExpect(jsonPath("$.details.genres[0]").value("Kryminał"));
        bookApiClient
                .book(both)
                .andExpect(jsonPath("$.details.genres.length()").value(1))
                .andExpect(jsonPath("$.details.genres[0]").value("Kryminał"));
        mockMvc.perform(get("/api/books/series/" + series))
                .andExpect(jsonPath("$.mainGenres[0]").value("Kryminał"));
        mockMvc.perform(get("/api/books/genres"))
                .andExpect(jsonPath(genre("Krymnał")).isEmpty())
                .andExpect(jsonPath(genre("Kryminał") + ".books").value(2));
    }

    @Test
    void shouldRefuseToMergeAGenreIntoItselfOrAMissingOne() throws Exception {
        addBookWithGenres("Ubik", "\"Fantastyka naukowa\"");
        UUID genre = idOf("Fantastyka naukowa");

        merge(genre, genre)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.genre.mergeIntoItself"));
        merge(genre, UUID.randomUUID())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("book.genre.notFound"));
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
