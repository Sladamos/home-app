package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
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
class BookApiCharacterizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        JdbcTestUtils.deleteFromTables(jdbcTemplate, "book_author", "book_genre", "book", "author", "genre");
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

    static Stream<Arguments> invalidBooks() {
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
