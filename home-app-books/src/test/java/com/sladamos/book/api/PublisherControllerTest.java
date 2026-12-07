package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class PublisherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private void addBookPublishedBy(String title, String publisher) throws Exception {
        bookApiClient.addBook("{\"title\":\"" + title + "\",\"authors\":[\"Stanisław Lem\"],"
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
}
