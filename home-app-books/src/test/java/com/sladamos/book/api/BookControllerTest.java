package com.sladamos.book.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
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
import org.springframework.test.web.servlet.ResultActions;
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

    private static final String ON_SHELF = "{\"status\":\"ON_SHELF\"}";

    private static final String WISHLIST = "{\"status\":\"WISHLIST\"}";

    private static final String LENT_TO_ANIA = "{\"status\":\"LENT_TO\",\"person\":\"Ania\",\"since\":\"2026-03-01\"}";

    private static final String FINISHED_ON_APRIL_2 = "{\"status\":\"FINISHED\",\"finishedOn\":\"2026-04-02\"}";

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private ResultActions patchBook(UUID id, String json) throws Exception {
        return mockMvc.perform(patch("/api/books/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String copyPath(UUID id) {
        return "/api/books/" + id + "/copy";
    }

    private String readingPath(UUID id) {
        return "/api/books/" + id + "/reading";
    }

    private String trashPath(UUID id) {
        return "/api/books/" + id + "/trash";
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
    void shouldPatchOnlyTitleWhenOnlyTitleIsSent() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"title\":\"Diuna. Mesjasz\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna. Mesjasz"))
                .andExpect(jsonPath("$.authors[0]").value("Frank Herbert"))
                .andExpect(jsonPath("$.details.publisher").value("Rebis"))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"));
    }

    @Test
    void shouldReplaceAllDetailsWhenPatchSendsDetails() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"details\":{\"rating\":4}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna"))
                .andExpect(jsonPath("$.details.rating").value(4))
                .andExpect(jsonPath("$.details.publisher").value(nullValue()))
                .andExpect(jsonPath("$.details.favorite").value(false));
    }

    @Test
    void shouldGiveSameResultWhenSamePatchIsRepeated() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);
        String patch = "{\"authors\":[\"Frank Herbert\",\"Brian Herbert\"]}";

        for (int attempt = 0; attempt < 2; attempt++) {
            patchBook(id, patch).andExpect(status().isOk()).andExpect(jsonPath("$.authors", hasSize(2)));
        }
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
            {"title":" "}                     | 400 | book.validation.title
            {"details":{"rating":7}}          | 400 | book.validation.rating
            {"authors":[]}                    | 422 | book.authors.required
            """)
    void shouldRejectInvalidPatch(String patch, int status, String messageKey) throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, patch)
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void shouldAnswerPatchOfMissingBookWithNotFound() throws Exception {
        patchBook(UUID.randomUUID(), "{\"title\":\"T\"}").andExpect(status().isNotFound());
    }

    @Test
    void shouldLendBookAndTakeItBackWithRepeatableRequests() throws Exception {
        UUID id = bookApiClient.addBook("Lent", ON_SHELF);

        bookApiClient.putJson(copyPath(id), LENT_TO_ANIA).andExpect(status().isNoContent());
        bookApiClient.putJson(copyPath(id), LENT_TO_ANIA).andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.copy.person").value("Ania"))
                .andExpect(jsonPath("$.copy.since").value("2026-03-01"));

        bookApiClient.putJson(copyPath(id), ON_SHELF).andExpect(status().isNoContent());
        bookApiClient.putJson(copyPath(id), ON_SHELF).andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldBorrowBookGiveItBackAndAcquireIt() throws Exception {
        UUID id = bookApiClient.addBook("Borrowed", WISHLIST);

        bookApiClient
                .putJson(copyPath(id), "{\"status\":\"BORROWED_FROM\",\"person\":\"Tomek\",\"since\":\"2026-02-01\"}")
                .andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("BORROWED_FROM"));

        bookApiClient
                .putJson(
                        copyPath(id),
                        "{\"status\":\"RETURNED_TO_OWNER\",\"person\":\"Tomek\",\"since\":\"2026-02-20\"}")
                .andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("RETURNED_TO_OWNER"))
                .andExpect(jsonPath("$.copy.since").value("2026-02-20"));

        bookApiClient.putJson(copyPath(id), ON_SHELF).andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldRefuseUnreachableCopyStateWithUnprocessableProblem() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);

        bookApiClient
                .putJson(copyPath(id), WISHLIST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.copy.wishlist.notReachable"));
    }

    @Test
    void shouldRejectCopyStateWithoutPersonInTheFutureOrWithoutStatus() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        bookApiClient
                .putJson(copyPath(id), "{\"status\":\"LENT_TO\",\"since\":\"2026-03-01\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.person"));
        bookApiClient
                .putJson(copyPath(id), "{\"status\":\"LENT_TO\",\"person\":\"Ania\",\"since\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copyDate"));
        bookApiClient
                .putJson(copyPath(id), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copy"));
    }

    @Test
    void shouldStartFinishOnDateAndResetReadingWithRepeatableRequests() throws Exception {
        UUID id = bookApiClient.addBook("Read", "null");

        bookApiClient.putJson(readingPath(id), "{\"status\":\"READING\"}").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("READING"));

        bookApiClient.putJson(readingPath(id), FINISHED_ON_APRIL_2).andExpect(status().isNoContent());
        bookApiClient.putJson(readingPath(id), FINISHED_ON_APRIL_2).andExpect(status().isNoContent());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value("2026-04-02"));

        bookApiClient.putJson(readingPath(id), "{\"status\":\"NOT_READ\"}").andExpect(status().isNoContent());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("NOT_READ"));
    }

    @Test
    void shouldFinishReadingWithoutDateWhenNoneIsGiven() throws Exception {
        UUID id = bookApiClient.addBook("Read", "null");

        bookApiClient.putJson(readingPath(id), "{\"status\":\"FINISHED\"}").andExpect(status().isNoContent());

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value(nullValue()));
    }

    @Test
    void shouldRejectFinishingInTheFutureOrWithoutStatus() throws Exception {
        UUID id = bookApiClient.addBook("Read", "null");
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        bookApiClient
                .putJson(readingPath(id), "{\"status\":\"FINISHED\",\"finishedOn\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.readDate"));
        bookApiClient
                .putJson(readingPath(id), "{\"finishedOn\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.reading"));
    }

    @Test
    void shouldMoveBookToTrashAndRestoreItWithRepeatableRequests() throws Exception {
        UUID id = bookApiClient.addBook("Trashed", "null");

        mockMvc.perform(put(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(put(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/books")).andExpect(jsonPath("$[*].id", not(hasItem(id.toString()))));

        mockMvc.perform(delete(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(delete(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/books")).andExpect(jsonPath("$[*].id", hasItem(id.toString())));
    }

    @Test
    void shouldAnswerOperationsOnMissingBookWithNotFound() throws Exception {
        UUID missing = UUID.randomUUID();

        bookApiClient.putJson(copyPath(missing), ON_SHELF).andExpect(status().isNotFound());
        bookApiClient.putJson(readingPath(missing), "{\"status\":\"READING\"}").andExpect(status().isNotFound());
        mockMvc.perform(put(trashPath(missing))).andExpect(status().isNotFound());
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
