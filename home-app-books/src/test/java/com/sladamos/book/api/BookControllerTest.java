package com.sladamos.book.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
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
                "description": "Pustynna planeta",
                "rating": 5,
                "favorite": true,
                "coverColor": "#1d2f6b",
                "edition": {
                  "isbn": "978-83-8188-016-9",
                  "publisher": "Rebis",
                  "publicationDate": "2021-05-12",
                  "binding": "HARDCOVER",
                  "language": "PL",
                  "pageCount": 702,
                  "filmCover": true
                }
              },
              "copy": {"status": "LENT_TO", "person": "Ania", "since": "2026-01-10"},
              "reading": {"status": "FINISHED", "finishedOn": "2025-12-24"}
            }
            """;

    private static final String SHELF_OF_ALL = "/api/books?size=100";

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

    private ResultActions patchCopy(UUID id, String copyJson) throws Exception {
        return patchBook(id, "{\"copy\":" + copyJson + "}");
    }

    private ResultActions patchReading(UUID id, String readingJson) throws Exception {
        return patchBook(id, "{\"reading\":" + readingJson + "}");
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
                .andExpect(jsonPath("$.authors.authorship").value("NAMED"))
                .andExpect(jsonPath("$.authors.names[0]").value("Frank Herbert"))
                .andExpect(jsonPath("$.details.genres[0]").value("Science fiction"))
                .andExpect(jsonPath("$.details.description").value("Pustynna planeta"))
                .andExpect(jsonPath("$.details.coverColor").value("#1d2f6b"))
                .andExpect(jsonPath("$.details.edition.isbn").value("978-83-8188-016-9"))
                .andExpect(jsonPath("$.details.edition.publisher").value("Rebis"))
                .andExpect(jsonPath("$.details.edition.publicationYear").value(2021))
                .andExpect(jsonPath("$.details.edition.publicationDate").value("2021-05-12"))
                .andExpect(jsonPath("$.details.edition.binding").value("HARDCOVER"))
                .andExpect(jsonPath("$.details.edition.language").value("pl"))
                .andExpect(jsonPath("$.details.edition.pageCount").value(702))
                .andExpect(jsonPath("$.details.edition.filmCover").value(true))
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
                "{\"title\":\"Solaris\",\"authors\":[\"Stanisław Lem\"],\"details\":{\"edition\":{\"isbn\":\" \"},\"genres\":null}}");

        bookApiClient
                .book(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.edition.isbn").value(nullValue()))
                .andExpect(jsonPath("$.details.edition.publicationYear").value(nullValue()))
                .andExpect(jsonPath("$.details.edition.filmCover").value(false))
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

        mockMvc.perform(get(SHELF_OF_ALL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[*].book.title", hasItem("Shelf book")));
    }

    @Test
    void shouldServeShelfInPagesFilteredSearchedAndSorted() throws Exception {
        bookApiClient.addBook("Zzz Prus Lent", LENT_TO_ANIA);
        bookApiClient.addBook("Zzz Prus Shelf", ON_SHELF);
        bookApiClient.addBook("Zzz Other Lent", LENT_TO_ANIA);

        mockMvc.perform(get("/api/books?shelf=LENT_TO&search=zzz&sort=TITLE&page=0&size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries", hasSize(1)))
                .andExpect(jsonPath("$.entries[0].book.title").value("Zzz Other Lent"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalBooks").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get("/api/books").param("shelf", "LENT_TO").param("search", "zzz prus"))
                .andExpect(jsonPath("$.entries[*].book.title", contains("Zzz Prus Lent")))
                .andExpect(jsonPath("$.size").value(12));
    }

    @Test
    void shouldCountShelvesForHero() throws Exception {
        UUID reading =
                bookApiClient.addBook("{\"title\":\"Hero\",\"authors\":[\"A\"],\"reading\":{\"status\":\"READING\"}}");

        mockMvc.perform(get("/api/books/shelves"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelves[0].shelf").value("ALL"))
                .andExpect(jsonPath("$.shelves[?(@.shelf == 'ON_SHELF')].books", hasItem(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.currentlyReading[*].id", hasItem(reading.toString())))
                .andExpect(jsonPath("$.trashedBooks").isNumber());
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
            shelf=UNKNOWN | book.validation.query
            sort=NEWEST   | book.validation.query
            page=-1       | book.validation.page
            size=500      | book.validation.pageSize
            """)
    void shouldRejectWrongShelfQuery(String query, String messageKey) throws Exception {
        mockMvc.perform(get("/api/books?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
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
            {"title":"T","authors":["A"],"details":{"edition":{"pageCount":-1}}}             | 400 | book.validation.pages
            {"title":"T","authors":["A"],"details":{"edition":{"isbn":"123"}}}               | 400 | book.validation.isbn
            {"title":"T","authors":["A"],"details":{"edition":{"language":"polski"}}}        | 400 | book.validation.language
            {"title":"T","authors":["A"],"details":{"edition":{"publicationYear":0}}}        | 400 | book.validation.publicationYear
            {"title":"T","authors":["A"],"details":{"edition":{"publicationYear":2020,"publicationDate":"2019-01-02"}}} | 400 | book.validation.publicationDate
            {"title":"T","authorship":"UNKNOWN","authors":["A"]}                            | 422 | book.authors.unnamedWithNames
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
        mockMvc.perform(get(SHELF_OF_ALL)).andExpect(jsonPath("$.entries[?(@.book.id == '" + id + "')]", hasSize(1)));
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
                .andExpect(jsonPath("$.details.edition.publisher").value(nullValue()))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.reading.status").value("FINISHED"));
    }

    @Test
    void shouldPatchOnlyTitleWhenOnlyTitleIsSent() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"title\":\"Diuna. Mesjasz\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna. Mesjasz"))
                .andExpect(jsonPath("$.authors.names[0]").value("Frank Herbert"))
                .andExpect(jsonPath("$.details.edition.publisher").value("Rebis"))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"));
    }

    @Test
    void shouldChangeOnlyTheSentDetailWhenPatchSendsOneDetail() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"details\":{\"rating\":4}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna"))
                .andExpect(jsonPath("$.details.rating").value(4))
                .andExpect(jsonPath("$.details.genres[0]").value("Science fiction"))
                .andExpect(jsonPath("$.details.description").value("Pustynna planeta"))
                .andExpect(jsonPath("$.details.favorite").value(true))
                .andExpect(jsonPath("$.details.coverColor").value("#1d2f6b"))
                .andExpect(jsonPath("$.details.edition.isbn").value("978-83-8188-016-9"))
                .andExpect(jsonPath("$.details.edition.publisher").value("Rebis"))
                .andExpect(jsonPath("$.details.edition.pageCount").value(702));
    }

    @Test
    void shouldClearOnlyTheFieldSentAsNull() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"details\":{\"edition\":{\"isbn\":null},\"description\":null}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.edition.isbn").value(nullValue()))
                .andExpect(jsonPath("$.details.description").value(nullValue()))
                .andExpect(jsonPath("$.details.edition.publisher").value("Rebis"))
                .andExpect(jsonPath("$.details.rating").value(5));
    }

    @Test
    void shouldReplaceTheWholeListOfGenres() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"details\":{\"genres\":[\"Klasyka\"]}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.genres", hasSize(1)))
                .andExpect(jsonPath("$.details.genres[0]").value("Klasyka"));
    }

    @Test
    void shouldTakeTheBookBackWhenThePersonIsCleared() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchCopy(id, "{\"status\":\"ON_SHELF\",\"person\":null,\"since\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.copy.status").value("ON_SHELF"))
                .andExpect(jsonPath("$.copy.person").value(nullValue()));
    }

    @Test
    void shouldRejectAPatchWithAValueOfTheWrongType() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);

        patchBook(id, "{\"details\":{\"rating\":\"pięć\"}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.query"));
    }

    @Test
    void shouldGiveSameResultWhenSamePatchIsRepeated() throws Exception {
        UUID id = bookApiClient.addBook(FULL_BOOK);
        String patch = "{\"authors\":[\"Frank Herbert\",\"Brian Herbert\"]}";

        for (int attempt = 0; attempt < 2; attempt++) {
            patchBook(id, patch).andExpect(status().isOk()).andExpect(jsonPath("$.authors.names", hasSize(2)));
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

        patchCopy(id, LENT_TO_ANIA).andExpect(status().isOk());
        patchCopy(id, LENT_TO_ANIA).andExpect(status().isOk());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.copy.person").value("Ania"))
                .andExpect(jsonPath("$.copy.since").value("2026-03-01"));

        patchCopy(id, ON_SHELF).andExpect(status().isOk());
        patchCopy(id, ON_SHELF).andExpect(status().isOk());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldBorrowBookGiveItBackAndAcquireIt() throws Exception {
        UUID id = bookApiClient.addBook("Borrowed", WISHLIST);

        patchCopy(id, "{\"status\":\"BORROWED_FROM\",\"person\":\"Tomek\",\"since\":\"2026-02-01\"}")
                .andExpect(status().isOk());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("BORROWED_FROM"));

        patchCopy(id, "{\"status\":\"RETURNED_TO_OWNER\",\"person\":\"Tomek\",\"since\":\"2026-02-20\"}")
                .andExpect(status().isOk());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.copy.status").value("RETURNED_TO_OWNER"))
                .andExpect(jsonPath("$.copy.since").value("2026-02-20"));

        patchCopy(id, ON_SHELF).andExpect(status().isOk());
        bookApiClient.book(id).andExpect(jsonPath("$.copy.status").value("ON_SHELF"));
    }

    @Test
    void shouldRefuseUnreachableCopyStateWithUnprocessableProblem() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);

        patchCopy(id, WISHLIST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.copy.wishlist.notReachable"));
    }

    @Test
    void shouldRejectCopyStateWithoutPersonInTheFutureOrWithoutStatus() throws Exception {
        UUID id = bookApiClient.addBook("On shelf", ON_SHELF);
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        patchCopy(id, "{\"status\":\"LENT_TO\",\"since\":\"2026-03-01\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.person"));
        patchCopy(id, "{\"status\":\"LENT_TO\",\"person\":\"Ania\",\"since\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copyDate"));
        patchCopy(id, "{\"status\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.copy"));
    }

    @Test
    void shouldStartFinishOnDateAndResetReadingWithRepeatableRequests() throws Exception {
        UUID id = bookApiClient.addBook("Read", "null");

        patchReading(id, "{\"status\":\"READING\"}").andExpect(status().isOk());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("READING"));

        patchReading(id, FINISHED_ON_APRIL_2).andExpect(status().isOk());
        patchReading(id, FINISHED_ON_APRIL_2).andExpect(status().isOk());
        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value("2026-04-02"));

        patchReading(id, "{\"status\":\"NOT_READ\"}").andExpect(status().isOk());
        bookApiClient.book(id).andExpect(jsonPath("$.reading.status").value("NOT_READ"));
    }

    @Test
    void shouldFinishReadingWithoutDateWhenNoneIsGiven() throws Exception {
        UUID id = bookApiClient.addBook("Read", "null");

        patchReading(id, "{\"status\":\"FINISHED\"}").andExpect(status().isOk());

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value(nullValue()));
    }

    @Test
    void shouldRejectFinishingInTheFutureOrWithoutStatus() throws Exception {
        UUID id = bookApiClient.addBook("Read", "null");
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        patchReading(id, "{\"status\":\"FINISHED\",\"finishedOn\":\"" + tomorrow + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.readDate"));
        patchReading(id, "{\"status\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.reading"));
    }

    @Test
    void shouldMoveBookToTrashAndRestoreItWithRepeatableRequests() throws Exception {
        UUID id = bookApiClient.addBook("Trashed", "null");

        mockMvc.perform(put(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(put(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(get(SHELF_OF_ALL)).andExpect(jsonPath("$.entries[*].book.id", not(hasItem(id.toString()))));

        mockMvc.perform(delete(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(delete(trashPath(id))).andExpect(status().isNoContent());
        mockMvc.perform(get(SHELF_OF_ALL)).andExpect(jsonPath("$.entries[*].book.id", hasItem(id.toString())));
    }

    @Test
    void shouldSaveDataCopyAndReadingWithOnePatch() throws Exception {
        UUID id = bookApiClient.addBook("Draft", ON_SHELF);
        String json =
                """
                {
                  "title": "Diuna",
                  "details": {"rating": 4, "favorite": true, "coverColor": "#ABCDEF"},
                  "copy": {"status": "LENT_TO", "person": "Ania", "since": "2026-03-01"},
                  "reading": {"status": "FINISHED", "finishedOn": "2026-04-02"}
                }
                """;

        patchBook(id, json).andExpect(status().isOk());
        patchBook(id, json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna"))
                .andExpect(jsonPath("$.details.rating").value(4))
                .andExpect(jsonPath("$.details.coverColor").value("#abcdef"))
                .andExpect(jsonPath("$.copy.status").value("LENT_TO"))
                .andExpect(jsonPath("$.copy.person").value("Ania"))
                .andExpect(jsonPath("$.reading.status").value("FINISHED"))
                .andExpect(jsonPath("$.reading.finishedOn").value("2026-04-02"));
    }

    @Test
    void shouldChangeNothingWhenAnyPartOfPatchIsRefused() throws Exception {
        UUID id = bookApiClient.addBook("Draft", ON_SHELF);

        patchBook(id, "{\"title\":\"Diuna\",\"copy\":" + WISHLIST + ",\"reading\":{\"status\":\"READING\"}}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.copy.wishlist.notReachable"));

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.title").value("Draft"))
                .andExpect(jsonPath("$.copy.status").value("ON_SHELF"))
                .andExpect(jsonPath("$.reading.status").value("NOT_READ"));
    }

    @Test
    void shouldGiveNewBookPurpleCoverUnlessAnotherColorIsChosen() throws Exception {
        UUID purple = bookApiClient.addBook("Purple", ON_SHELF);
        UUID green = bookApiClient.addBook(
                "{\"title\":\"Green\",\"authors\":[\"A\"],\"details\":{\"coverColor\":\"#2f8a3e\"}}");

        bookApiClient.book(purple).andExpect(jsonPath("$.details.coverColor").value("#6d28d9"));
        bookApiClient.book(green).andExpect(jsonPath("$.details.coverColor").value("#2f8a3e"));
    }

    @Test
    void shouldRejectCoverColorThatIsNotHex() throws Exception {
        UUID id = bookApiClient.addBook("Draft", ON_SHELF);

        patchBook(id, "{\"details\":{\"coverColor\":\"zielony\"}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.coverColor"));
    }

    @Test
    void shouldKeepBookWithoutNamedAuthor() throws Exception {
        UUID id = bookApiClient.addBook("{\"title\":\"Encyklopedia\",\"authorship\":\"COLLECTIVE\"}");

        bookApiClient
                .book(id)
                .andExpect(jsonPath("$.authors.authorship").value("COLLECTIVE"))
                .andExpect(jsonPath("$.authors.names").isEmpty());
        patchBook(id, "{\"authorship\":\"NAMED\",\"authors\":[\"Jan Kowalski\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authors.authorship").value("NAMED"))
                .andExpect(jsonPath("$.authors.names[0]").value("Jan Kowalski"));
    }

    @Test
    void shouldFilterShelfByColorShadeBindingAndLanguage() throws Exception {
        bookApiClient.addBook(FULL_BOOK);
        bookApiClient.addBook("Draft", ON_SHELF);

        mockMvc.perform(get("/api/books?color=BLUE")).andExpect(jsonPath("$.entries[*].book.title", contains("Diuna")));
        mockMvc.perform(get("/api/books?binding=HARDCOVER&language=pl"))
                .andExpect(jsonPath("$.entries[*].book.title", contains("Diuna")));
        mockMvc.perform(get("/api/books?language=en"))
                .andExpect(jsonPath("$.totalBooks").value(0));
        mockMvc.perform(get("/api/books?sort=COLORS"))
                .andExpect(jsonPath("$.entries[*].book.title", contains("Draft", "Diuna")));
        mockMvc.perform(get("/api/books?language=polski"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.language"));
    }

    @Test
    void shouldAnswerOperationsOnMissingBookWithNotFound() throws Exception {
        UUID missing = UUID.randomUUID();

        patchCopy(missing, ON_SHELF).andExpect(status().isNotFound());
        patchReading(missing, "{\"status\":\"READING\"}").andExpect(status().isNotFound());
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
                .andExpect(jsonPath("$.details.edition.publisher").value("Rebis"));
        mockMvc.perform(put("/api/books/" + duplicateId + "/duplicate-of/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diuna (1)"));
        mockMvc.perform(get(SHELF_OF_ALL))
                .andExpect(jsonPath("$.entries[?(@.book.title == 'Diuna (2)')]").isEmpty());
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
