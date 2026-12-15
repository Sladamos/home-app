package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class PublisherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private UUID addBookPublishedBy(String title, String publisher) throws Exception {
        return bookApiClient.addBook("{\"title\":\"" + title + "\",\"authors\":[\"Stanisław Lem\"],"
                + "\"details\":{\"edition\":{\"publisher\":\"" + publisher + "\"}}}");
    }

    @Test
    void shouldListThePublishersOfTheBooksForSuggestions() throws Exception {
        addBookPublishedBy("Solaris", "Literackie");
        addBookPublishedBy("Eden", "Literackie");
        addBookPublishedBy("Diuna", "Rebis");

        mockMvc.perform(get("/api/books/publishers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("Literackie"))
                .andExpect(jsonPath("$[1]").value("Rebis"));
    }

    private ResultActions rename(String from, String to) throws Exception {
        return mockMvc.perform(patch("/api/books/publishers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"from\":\"" + from + "\",\"to\":\"" + to + "\"}"));
    }

    private String publisher(String name) {
        return "$[?(@.name == '" + name + "')]";
    }

    @Test
    void listsEverySpellingWithItsBooks() throws Exception {
        addBookPublishedBy("Morderstwo w Orient Expressie", "HarperCollins");
        addBookPublishedBy("Dziesięciu Murzynków", "HarperCollins");
        addBookPublishedBy("Śmierć na Nilu", "Harper Collins");

        mockMvc.perform(get("/api/books/publishers/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(publisher("HarperCollins") + ".books").value(2))
                .andExpect(jsonPath(publisher("Harper Collins") + ".books").value(1));
    }

    @Test
    void renamesThePublisherInEveryBookWithThatSpellingOnly() throws Exception {
        UUID right = addBookPublishedBy("Morderstwo w Orient Expressie", "HarperCollins");
        UUID wrong = addBookPublishedBy("Śmierć na Nilu", "Harper Collins");
        UUID other = addBookPublishedBy("Lśnienie", "Albatros");

        rename("Harper Collins", " HarperCollins ").andExpect(status().isNoContent());
        rename("Harper Collins", "HarperCollins").andExpect(status().isNoContent());

        bookApiClient
                .book(wrong)
                .andExpect(jsonPath("$.details.edition.publisher").value("HarperCollins"));
        bookApiClient
                .book(right)
                .andExpect(jsonPath("$.details.edition.publisher").value("HarperCollins"));
        bookApiClient
                .book(other)
                .andExpect(jsonPath("$.details.edition.publisher").value("Albatros"));
        mockMvc.perform(get("/api/books/publishers/usage"))
                .andExpect(jsonPath(publisher("HarperCollins") + ".books").value(2))
                .andExpect(jsonPath(publisher("Harper Collins")).isEmpty());
    }

    @Test
    void refusesAnEmptyName() throws Exception {
        addBookPublishedBy("Śmierć na Nilu", "Harper Collins");

        rename("Harper Collins", "  ").andExpect(status().isBadRequest());
    }

    @Test
    void findsBooksByPublisher() throws Exception {
        addBookPublishedBy("Śmierć na Nilu", "Harper Collins");
        addBookPublishedBy("Lśnienie", "Albatros");

        mockMvc.perform(get("/api/books").param("search", "harper col"))
                .andExpect(jsonPath("$.totalBooks").value(1))
                .andExpect(jsonPath("$.entries[0].book.title").value("Śmierć na Nilu"));
    }
}
