package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.model.BookStatus;
import com.sladamos.book.legacy.model.GenreEntity;
import com.sladamos.book.legacy.repository.BookEntityRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BookIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookEntityRepository bookEntityRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BookQueries bookQueries;

    private final UUID existingId = UUID.randomUUID();

    private void givenExistingBook() {
        BookEntity existingBook = new BookEntityBuilder()
                .id(existingId)
                .title("Test Book")
                .isbn("1234567890")
                .publisher("Test Publisher")
                .description("desc")
                .pages(100)
                .authors(Set.of(new AuthorEntity("Author1")))
                .genres(Set.of(new GenreEntity("Genre1")))
                .borrowedBy("Jan Kowalski")
                .status(BookStatus.ON_SHELF)
                .rating(5)
                .favorite(true)
                .readDate(LocalDate.of(2023, 1, 1))
                .coverImage("testImage".getBytes())
                .creationDate(LocalDateTime.parse("2023-01-01T10:00:00"))
                .modificationDate(LocalDateTime.parse("2023-01-02T10:00:00"))
                .build();
        bookEntityRepository.save(existingBook);
    }

    @AfterEach
    void tearDown() {
        JdbcTestUtils.deleteFromTables(jdbcTemplate, "book_author", "book_genre", "book", "author", "genre");
    }

    @Test
    void shouldDeleteExistingBookProperly() throws Exception {
        givenExistingBook();
        mockMvc.perform(delete("/api/books/" + existingId)).andExpect(status().isOk());
        assertThat(bookEntityRepository.findById(existingId)).isEmpty();
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNotExistingBook() throws Exception {
        mockMvc.perform(delete("/api/books/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void shouldUpdateExistingBook() throws Exception {
        givenExistingBook();
        String updatedTitle = "Updated title";
        Map<String, Object> patch = Map.ofEntries(Map.entry("title", updatedTitle));
        mockMvc.perform(patch("/api/books/" + existingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patch)))
                .andExpect(status().isOk());
        BookEntity updated = bookEntityRepository.findById(existingId).orElseThrow();

        assertAll(
                () -> assertThat(updated.getTitle()).isEqualTo(updatedTitle),
                () -> assertThat(updated.getCreationDate()).isNotNull(),
                () -> assertThat(updated.getModificationDate())
                        .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)));
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingNotExistingBook() throws Exception {
        Map<String, Object> patch = Map.ofEntries(Map.entry("title", "New title"));
        mockMvc.perform(patch("/api/books/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patch)))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldProperlyCreateNewBook() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> request = Map.ofEntries(
                Map.entry("title", "New Book"),
                Map.entry("isbn", "0987654321"),
                Map.entry("publisher", "New Publisher"),
                Map.entry("description", "New description"),
                Map.entry("pages", 200),
                Map.entry("authors", List.of("New Author")),
                Map.entry("genres", List.of("New Genre")),
                Map.entry("borrowedBy", "Adam Nowak"),
                Map.entry("status", "BORROWED"),
                Map.entry("rating", 4),
                Map.entry("favorite", true),
                Map.entry("readDate", LocalDate.of(2024, 3, 3)),
                Map.entry("coverImage", "newImage".getBytes()));
        mockMvc.perform(put("/api/books/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        BookEntity created = bookEntityRepository.findById(id).orElseThrow();
        assertAll(
                () -> assertThat(created.getId()).isEqualTo(id),
                () -> assertThat(created.getTitle()).isEqualTo("New Book"),
                () -> assertThat(created.getIsbn()).isEqualTo("0987654321"),
                () -> assertThat(created.getPublisher()).isEqualTo("New Publisher"),
                () -> assertThat(created.getDescription()).isEqualTo("New description"),
                () -> assertThat(created.getPages()).isEqualTo(200),
                () -> assertThat(created.getAuthors())
                        .extracting(AuthorEntity::getName)
                        .containsExactly("New Author"),
                () -> assertThat(created.getGenres())
                        .extracting(GenreEntity::getName)
                        .containsExactly("New Genre"),
                () -> assertThat(created.getBorrowedBy()).isEqualTo("Adam Nowak"),
                () -> assertThat(created.getStatus()).isEqualTo(BookStatus.BORROWED),
                () -> assertThat(created.getRating()).isEqualTo(4),
                () -> assertThat(created.isFavorite()).isTrue(),
                () -> assertThat(created.getReadDate()).isEqualTo(LocalDate.of(2024, 3, 3)),
                () -> assertThat(created.getCoverImage()).isEqualTo("newImage".getBytes()),
                () -> assertThat(created.getCreationDate())
                        .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)),
                () -> assertThat(created.getModificationDate())
                        .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)));
    }

    @Test
    void shouldProperlyDuplicateBook() throws Exception {
        givenExistingBook();
        mockMvc.perform(post("/api/books/" + existingId + "/duplicate").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", not(existingId.toString())))
                .andExpect(jsonPath("$.title").value("Test Book (1)"))
                .andExpect(result -> {
                    String json = result.getResponse().getContentAsString();
                    LocalDateTime creationDate = LocalDateTime.parse(JsonPath.read(json, "$.creationDate"));
                    LocalDateTime modificationDate = LocalDateTime.parse(JsonPath.read(json, "$.modificationDate"));
                    assertAll(
                            () -> assertThat(creationDate)
                                    .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)),
                            () -> assertThat(modificationDate)
                                    .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)));
                });
    }

    @Test
    void shouldProperlyReplaceExistingBook() throws Exception {
        givenExistingBook();
        Map<String, Object> request = Map.ofEntries(
                Map.entry("title", "New Book"),
                Map.entry("isbn", "0987654321"),
                Map.entry("publisher", "New Publisher"),
                Map.entry("description", "New description"),
                Map.entry("pages", 200),
                Map.entry("authors", List.of("New Author")),
                Map.entry("genres", List.of("New Genre")),
                Map.entry("borrowedBy", "Adam Nowak"),
                Map.entry("status", "BORROWED"),
                Map.entry("rating", 4),
                Map.entry("favorite", false),
                Map.entry("readDate", LocalDate.of(2024, 4, 4)),
                Map.entry("coverImage", "replaceImage".getBytes()));
        mockMvc.perform(put("/api/books/" + existingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        BookEntity updated = bookEntityRepository.findById(existingId).orElseThrow();
        assertAll(
                () -> assertThat(updated.getId()).isEqualTo(existingId),
                () -> assertThat(updated.getTitle()).isEqualTo("New Book"),
                () -> assertThat(updated.getIsbn()).isEqualTo("0987654321"),
                () -> assertThat(updated.getPublisher()).isEqualTo("New Publisher"),
                () -> assertThat(updated.getDescription()).isEqualTo("New description"),
                () -> assertThat(updated.getPages()).isEqualTo(200),
                () -> assertThat(updated.getAuthors())
                        .extracting(AuthorEntity::getName)
                        .containsExactly("New Author"),
                () -> assertThat(updated.getGenres())
                        .extracting(GenreEntity::getName)
                        .containsExactly("New Genre"),
                () -> assertThat(updated.getBorrowedBy()).isEqualTo("Adam Nowak"),
                () -> assertThat(updated.getStatus()).isEqualTo(BookStatus.BORROWED),
                () -> assertThat(updated.getRating()).isEqualTo(4),
                () -> assertThat(updated.isFavorite()).isFalse(),
                () -> assertThat(updated.getReadDate()).isEqualTo(LocalDate.of(2024, 4, 4)),
                () -> assertThat(updated.getCoverImage()).isEqualTo("replaceImage".getBytes()),
                () -> assertThat(updated.getCreationDate())
                        .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)),
                () -> assertThat(updated.getModificationDate())
                        .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES)));
    }

    @Test
    void shouldReturnBadRequestWhenReplacingNotValidBook() throws Exception {
        givenExistingBook();
        Map<String, Object> request = Map.ofEntries(
                Map.entry("title", "New Book"),
                Map.entry("isbn", "123"),
                Map.entry("publisher", "New Publisher"),
                Map.entry("description", "New description"),
                Map.entry("pages", 200),
                Map.entry("authors", List.of("New Author")),
                Map.entry("genres", List.of("New Genre")));
        mockMvc.perform(put("/api/books/" + existingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldExposeListFieldsOfBook() throws Exception {
        putBook(UUID.randomUUID(), minimalBook("Dune")).andExpect(status().isOk());

        assertThat(onlyBook().keySet())
                .containsExactlyInAnyOrder(
                        "id",
                        "title",
                        "isbn",
                        "publisher",
                        "description",
                        "borrowedBy",
                        "status",
                        "pages",
                        "rating",
                        "favorite",
                        "creationDate",
                        "modificationDate",
                        "readDate",
                        "authors",
                        "genres",
                        "coverImage");
    }

    @Test
    void shouldPutNewBookOnShelfWhenStatusIsMissing() throws Exception {
        putBook(UUID.randomUUID(), minimalBook("Dune")).andExpect(status().isOk());

        assertThat(onlyBook()).containsEntry("status", "ON_SHELF");
    }

    @Test
    void shouldSkipBlankAuthorAndGenreNames() throws Exception {
        Map<String, Object> book = minimalBook("Dune");
        book.put("authors", List.of("Frank Herbert", " ", ""));
        book.put("genres", List.of("", "Sci-Fi"));

        putBook(UUID.randomUUID(), book).andExpect(status().isOk());

        Map<String, Object> stored = onlyBook();
        assertThat(stored.get("authors")).isEqualTo(List.of("Frank Herbert"));
        assertThat(stored.get("genres")).isEqualTo(List.of("Sci-Fi"));
    }

    @Test
    void shouldShareAuthorBetweenBooksWithSameAuthorName() throws Exception {
        putBook(UUID.randomUUID(), minimalBook("Dune")).andExpect(status().isOk());
        putBook(UUID.randomUUID(), minimalBook("Dune Messiah")).andExpect(status().isOk());

        assertThat(JdbcTestUtils.countRowsInTable(jdbcTemplate, "author")).isEqualTo(1);
        assertThat(JdbcTestUtils.countRowsInTable(jdbcTemplate, "book_author")).isEqualTo(2);
    }

    @Test
    void shouldStoreCoverThatIsNotAnImageUnchanged() throws Exception {
        byte[] cover = "not an image".getBytes();
        Map<String, Object> book = minimalBook("Dune");
        book.put("coverImage", Base64.getEncoder().encodeToString(cover));

        putBook(UUID.randomUUID(), book).andExpect(status().isOk());

        assertThat(Base64.getDecoder().decode((String) onlyBook().get("coverImage")))
                .isEqualTo(cover);
    }

    @Test
    void shouldAcceptRatingZero() throws Exception {
        Map<String, Object> book = minimalBook("Dune");
        book.put("rating", 0);

        putBook(UUID.randomUUID(), book).andExpect(status().isOk());

        assertThat(onlyBook()).containsEntry("rating", 0);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidBooks")
    void shouldRejectInvalidBookWithBadRequest(String reason, String field, Object value) throws Exception {
        Map<String, Object> book = minimalBook("Dune");
        book.put(field, value);

        putBook(UUID.randomUUID(), book).andExpect(status().isBadRequest());

        assertThat(JdbcTestUtils.countRowsInTable(jdbcTemplate, "book")).isZero();
    }

    Stream<Arguments> invalidBooks() {
        return Stream.of(
                Arguments.of("blank title", "title", "  "),
                Arguments.of("missing title", "title", null),
                Arguments.of("no authors", "authors", List.of()),
                Arguments.of("only blank authors", "authors", List.of(" ")),
                Arguments.of("isbn with 11 digits", "isbn", "12345678901"),
                Arguments.of("isbn-10 ending with X", "isbn", "123456789X"),
                Arguments.of("description over 300 chars", "description", "a".repeat(301)),
                Arguments.of("negative pages", "pages", -1),
                Arguments.of("rating above 5", "rating", 6),
                Arguments.of("negative rating", "rating", -1),
                Arguments.of(
                        "read date in future",
                        "readDate",
                        LocalDate.now().plusDays(1).toString()),
                Arguments.of("borrowed without borrower", "status", "BORROWED"));
    }

    @Test
    void shouldAcceptEmptyIsbnAndThirteenDigitIsbn() throws Exception {
        Map<String, Object> empty = minimalBook("Dune");
        empty.put("isbn", "");
        Map<String, Object> thirteen = minimalBook("Dune Messiah");
        thirteen.put("isbn", "9780441172719");

        putBook(UUID.randomUUID(), empty).andExpect(status().isOk());
        putBook(UUID.randomUUID(), thirteen).andExpect(status().isOk());

        assertThat(JdbcTestUtils.countRowsInTable(jdbcTemplate, "book")).isEqualTo(2);
    }

    @Test
    void shouldKeepFieldsMissingInPatch() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> book = minimalBook("Dune");
        book.put("pages", 412);
        book.put("favorite", true);
        putBook(id, book).andExpect(status().isOk());

        patchBook(id, Map.of("title", "Dune (Deluxe)")).andExpect(status().isOk());

        Map<String, Object> stored = onlyBook();
        assertThat(stored)
                .containsEntry("title", "Dune (Deluxe)")
                .containsEntry("pages", 412)
                .containsEntry("favorite", true)
                .containsEntry("authors", List.of("Frank Herbert"));
    }

    @Test
    void shouldReplaceAuthorsWhenPatchContainsThem() throws Exception {
        UUID id = UUID.randomUUID();
        putBook(id, minimalBook("Dune")).andExpect(status().isOk());

        patchBook(id, Map.of("authors", List.of("Brian Herbert"))).andExpect(status().isOk());

        assertThat(onlyBook()).containsEntry("authors", List.of("Brian Herbert"));
    }

    @Test
    void shouldRejectPatchThatBreaksValidation() throws Exception {
        UUID id = UUID.randomUUID();
        putBook(id, minimalBook("Dune")).andExpect(status().isOk());

        patchBook(id, Map.of("rating", 7)).andExpect(status().isBadRequest());

        assertThat(onlyBook()).containsEntry("rating", null);
    }

    @Test
    void shouldNumberDuplicatesWithNextFreeCounter() throws Exception {
        UUID id = UUID.randomUUID();
        putBook(id, minimalBook("Dune")).andExpect(status().isOk());

        String first = duplicate(id);
        String second = duplicate(id);

        assertThat(List.of(first, second)).containsExactly("Dune (1)", "Dune (2)");
    }

    @Test
    void shouldCopyAllFieldsExceptIdAndTitleWhenDuplicating() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> book = minimalBook("Dune");
        book.put("isbn", "9780441172719");
        book.put("pages", 412);
        book.put("rating", 5);
        book.put("genres", List.of("Sci-Fi"));
        putBook(id, book).andExpect(status().isOk());

        Map<String, Object> copy = readJson(mockMvc.perform(post("/api/books/" + id + "/duplicate"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());

        assertThat(copy.get("id")).isNotEqualTo(id.toString());
        assertThat(copy)
                .containsEntry("isbn", "9780441172719")
                .containsEntry("pages", 412)
                .containsEntry("rating", 5)
                .containsEntry("authors", List.of("Frank Herbert"))
                .containsEntry("genres", List.of("Sci-Fi"))
                .containsEntry("status", "ON_SHELF");
    }

    @Test
    void shouldReturnNotFoundWhenDuplicatingMissingBook() throws Exception {
        mockMvc.perform(post("/api/books/" + UUID.randomUUID() + "/duplicate")).andExpect(status().isNotFound());
    }

    @Test
    void shouldKeepAuthorsWhenBookIsDeleted() throws Exception {
        UUID id = UUID.randomUUID();
        putBook(id, minimalBook("Dune")).andExpect(status().isOk());

        mockMvc.perform(delete("/api/books/" + id)).andExpect(status().isOk());

        assertThat(JdbcTestUtils.countRowsInTable(jdbcTemplate, "book")).isZero();
        assertThat(JdbcTestUtils.countRowsInTable(jdbcTemplate, "author")).isEqualTo(1);
    }

    @Test
    void shouldShowBooksLentThroughTheOldApiWithBorrowerAndLoanDate() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> book = minimalBook("Dune");
        book.put("status", "BORROWED");
        book.put("borrowedBy", "Adam");
        putBook(id, book).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE book SET copy_since = DATE '2026-01-15' WHERE id = ?", id);

        book.put("title", "Dune, again");
        putBook(id, book).andExpect(status().isOk());

        BookView lent = bookQueries.book(new BookId(id)).orElseThrow();
        assertThat(lent.copyStatus()).isEqualTo(CopyStatus.LENT_TO);
        assertThat(lent.copyPerson()).isEqualTo("Adam");
        assertThat(lent.copySince()).isEqualTo(LocalDate.of(2026, 1, 15));

        book.put("status", "ON_SHELF");
        book.remove("borrowedBy");
        putBook(id, book).andExpect(status().isOk());

        BookView onShelf = bookQueries.book(new BookId(id)).orElseThrow();
        assertThat(onShelf.copyStatus()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(onShelf.copyPerson()).isNull();
        assertThat(onShelf.copySince()).isNull();
    }

    @Test
    void shouldDateNewLoansMadeThroughTheOldApiWithToday() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> book = minimalBook("Dune");
        book.put("status", "BORROWED");
        book.put("borrowedBy", "Adam");

        putBook(id, book).andExpect(status().isOk());

        assertThat(bookQueries.book(new BookId(id)).orElseThrow().copySince()).isEqualTo(LocalDate.now());
    }

    private Map<String, Object> minimalBook(String title) {
        Map<String, Object> book = new HashMap<>();
        book.put("title", title);
        book.put("authors", List.of("Frank Herbert"));
        return book;
    }

    private ResultActions putBook(UUID id, Map<String, Object> body) throws Exception {
        return mockMvc.perform(put("/api/books/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions patchBook(UUID id, Map<String, Object> body) throws Exception {
        return mockMvc.perform(patch("/api/books/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private String duplicate(UUID id) throws Exception {
        String json = mockMvc.perform(post("/api/books/" + id + "/duplicate"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return (String) readJson(json).get("title");
    }

    private Map<String, Object> onlyBook() throws Exception {
        String json = mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<Map<String, Object>> books = objectMapper
                .readValue(json, new TypeReference<Map<String, List<Map<String, Object>>>>() {})
                .get("books");
        assertThat(books).hasSize(1);
        return books.getFirst();
    }

    private Map<String, Object> readJson(String json) {
        return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
    }
}
