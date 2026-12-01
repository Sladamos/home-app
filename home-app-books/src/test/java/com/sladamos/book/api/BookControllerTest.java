package com.sladamos.book.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookControllerTest {

    private static final String FULL_BOOK =
            """
            {
              "title": " Diuna ",
              "authors": ["Frank Herbert"],
              "details": {
                "genres": ["Science fiction"],
                "isbn": "978-83-8188-016-9",
                "description": "Pustynna planeta",
                "publisher": "Rebis",
                "pageCount": 702,
                "rating": 5,
                "favorite": true
              },
              "copy": {"status": "LENT_TO", "person": "Ania", "since": "2026-01-10"},
              "reading": {"status": "FINISHED", "finishedOn": "2025-12-24"}
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    @Test
    void shouldCreateBookUnderClientIdWithAllDetailsAndReturnItsView() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/api/books/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FULL_BOOK))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.title").value("Diuna"))
                .andExpect(jsonPath("$.authors[0]").value("Frank Herbert"))
                .andExpect(jsonPath("$.details.genres[0]").value("Science fiction"))
                .andExpect(jsonPath("$.details.isbn").value("978-83-8188-016-9"))
                .andExpect(jsonPath("$.details.description").value("Pustynna planeta"))
                .andExpect(jsonPath("$.details.publisher").value("Rebis"))
                .andExpect(jsonPath("$.details.pageCount").value(702))
                .andExpect(jsonPath("$.details.rating").value(5))
                .andExpect(jsonPath("$.details.favorite").value(true))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.copy.person").value("Ania"))
                .andExpect(jsonPath("$.copy.since").value("2026-01-10"))
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value("2025-12-24"));
    }

    @Test
    void shouldPutBookWithoutOptionalFieldsOnShelfAsNotRead() throws Exception {
        UUID id = bookApiClient.addBook(
                "{\"title\":\"Solaris\",\"authors\":[\"Stanisław Lem\"],\"details\":{\"isbn\":\" \",\"genres\":null}}");

        bookApiClient
                .book(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.isbn").value(nullValue()))
                .andExpect(jsonPath("$.details.genres").isEmpty())
                .andExpect(jsonPath("$.details.rating").value(nullValue()))
                .andExpect(jsonPath("$.copy.status").value("ON_SHELF"))
                .andExpect(jsonPath("$.reading.status").value("NOT_READ"))
                .andExpect(jsonPath("$.coverId").value(nullValue()));
    }

    @Test
    void shouldAddBookBeingReadWithoutFinishDate() throws Exception {
        UUID id = bookApiClient.addBook(
                "{\"title\":\"Lalka\",\"authors\":[\"Bolesław Prus\"],\"reading\":{\"status\":\"READING\"}}");

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("READING"))
                .andExpect(jsonPath("$.reading.finishedOn").value(nullValue()));
    }

    @Test
    void shouldListBooksOnShelf() throws Exception {
        bookApiClient.addBook("Shelf book", "null");

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Shelf book")));
    }

    @Test
    void shouldAnswerMissingBookWithNotFoundProblem() throws Exception {
        mockMvc.perform(get("/api/books/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.messageKey").value("book.notFound"));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
            {"title":" ","authors":["A"]}                                   | 400 | book.validation.title
            {"title":"T","authors":["A"],"details":{"rating":7}}            | 400 | book.validation.rating
            {"title":"T","authors":["A"],"details":{"pageCount":-1}}        | 400 | book.validation.pages
            {"title":"T","authors":["A"],"details":{"isbn":"123"}}          | 400 | book.validation.isbn
            {"title":"T","authors":["A"],"copy":{}}                         | 400 | book.validation.copy
            {"title":"T","authors":["A"],"copy":{"status":"LENT_TO"}}       | 400 | book.validation.person
            {"title":"T","authors":["A"],"reading":{}}                      | 400 | book.validation.reading
            {"title":"T"}                                                   | 422 | book.authors.required
            """)
    void shouldRejectInvalidBookWithProblemNamingTheMessageKey(String json, int status, String messageKey)
            throws Exception {
        mockMvc.perform(put("/api/books/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void shouldRejectFutureCopyDate() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        String json = "{\"title\":\"T\",\"authors\":[\"A\"],\"copy\":{\"status\":\"LENT_TO\",\"person\":\"Ola\","
                + "\"since\":\"" + tomorrow + "\"}}";

        mockMvc.perform(put("/api/books/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copyDate"));
    }

    @Test
    void shouldGiveSameResultWhenSamePutIsRepeated() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        mockMvc.perform(put("/api/books/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FULL_BOOK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna"))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"));
        mockMvc.perform(get("/api/books")).andExpect(jsonPath("$[?(@.id == '" + id + "')]", hasSize(1)));
    }

    @Test
    void shouldReplaceCatalogDataButKeepCopyAndReadingOnPutOfExistingBook() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        mockMvc.perform(put("/api/books/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Diuna. Mesjasz\",\"authors\":[\"F. Herbert\"],"
                                + "\"copy\":{\"status\":\"WISHLIST\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna. Mesjasz"))
                .andExpect(jsonPath("$.details.publisher").value(nullValue()))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.reading.status").value("FINISHED"));
    }

    @Test
    void shouldChangeOnlyFieldsPresentInMergePatch() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        mockMvc.perform(patch("/api/books/" + id)
                        .contentType("application/merge-patch+json")
                        .content("{\"title\":\"Diuna. Mesjasz\",\"details\":{\"rating\":4,\"publisher\":null}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna. Mesjasz"))
                .andExpect(jsonPath("$.authors[0]").value("Frank Herbert"))
                .andExpect(jsonPath("$.details.rating").value(4))
                .andExpect(jsonPath("$.details.publisher").value(nullValue()))
                .andExpect(jsonPath("$.details.isbn").value("978-83-8188-016-9"))
                .andExpect(jsonPath("$.details.favorite").value(true))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"));
    }

    @Test
    void shouldGiveSameResultWhenSamePatchIsRepeated() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);
        String patch = "{\"authors\":[\"Frank Herbert\",\"Brian Herbert\"],\"details\":{\"genres\":null}}";

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(patch("/api/books/" + id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(patch))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.authors", hasSize(2)))
                    .andExpect(jsonPath("$.details.genres").isEmpty());
        }
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
            ["not", "an", "object"]           | book.validation.patch
            {"details":{"rating":"five"}}     | book.validation.patch
            {"title":null}                    | book.validation.title
            """)
    void shouldRejectInvalidMergePatch(String patch, String messageKey) throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        mockMvc.perform(patch("/api/books/" + id)
                        .contentType("application/merge-patch+json")
                        .content(patch))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void shouldAnswerPatchOfMissingBookWithNotFound() throws Exception {
        mockMvc.perform(patch("/api/books/" + UUID.randomUUID())
                        .contentType("application/merge-patch+json")
                        .content("{\"title\":\"T\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldDuplicateBookUnderClientIdOnlyOnce() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);
        UUID duplicateId = UUID.randomUUID();

        mockMvc.perform(put("/api/books/" + duplicateId + "/duplicate-of/" + id))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(duplicateId.toString()))
                .andExpect(jsonPath("$.title").value("Diuna (1)"))
                .andExpect(jsonPath("$.details.publisher").value("Rebis"));
        mockMvc.perform(put("/api/books/" + duplicateId + "/duplicate-of/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna (1)"));
        mockMvc.perform(get("/api/books"))
                .andExpect(jsonPath("$[?(@.title == 'Diuna (2)')]").isEmpty());
    }

    @Test
    void shouldAnswerDuplicateOfMissingBookWithNotFound() throws Exception {
        mockMvc.perform(put("/api/books/" + UUID.randomUUID() + "/duplicate-of/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldChangeAndRemoveCover() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        bookApiClient.uploadCover(id);
        mockMvc.perform(delete("/api/books/" + id + "/cover")).andExpect(status().isNoContent());

        bookApiClient.book(id).andExpect(jsonPath("$.coverId").value(nullValue()));
    }

    @Test
    void shouldRejectCoverThatIsNotAnImage() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        mockMvc.perform(put("/api/books/" + id + "/cover")
                        .contentType(MediaType.IMAGE_JPEG)
                        .content(new byte[] {1, 2, 3}))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.cover"));
    }
}
