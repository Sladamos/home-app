package com.sladamos.book.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookBackupControllerTest {

    private static final String ZIP = "application/zip";

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private byte[] downloadBackup() throws Exception {
        return mockMvc.perform(get("/api/books/backup"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
    }

    @Test
    void shouldDownloadLibraryAsNamedZipFile() throws Exception {
        bookApiClient.addBook("Backed up", "null");

        mockMvc.perform(get("/api/books/backup"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(ZIP))
                .andExpect(header().string(
                                HttpHeaders.CONTENT_DISPOSITION,
                                matchesPattern("attachment; filename=\"books-\\d{8}-\\d{6}\\.zip\"")));
    }

    @Test
    void shouldRestoreChangedBookFromBackupAndAllowRepeating() throws Exception {
        UUID id = bookApiClient.addBook("Original title", "null");
        byte[] backup = downloadBackup();
        bookApiClient.putJson("/api/books/" + id, "{\"title\":\"Changed\",\"authors\":[\"Frank Herbert\"]}");

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(put("/api/books/backup").contentType(ZIP).content(backup))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.restoredBooks").value(greaterThan(0)))
                    .andExpect(
                            jsonPath("$.books[?(@.id == '" + id + "')].hasIsbn").value(false));
        }

        bookApiClient.book(id).andExpect(jsonPath("$.title").value("Original title"));
    }

    @Test
    void shouldDownloadAPolishCsvSheet() throws Exception {
        String title = "Arkusz " + UUID.randomUUID();
        bookApiClient.addBook(title, "null");

        String sheet = mockMvc.perform(
                        get("/api/books/backup").param("format", "CSV").param("language", "PL"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string(
                                HttpHeaders.CONTENT_DISPOSITION,
                                matchesPattern("attachment; filename=\"books-\\d{8}-\\d{6}\\.csv\"")))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(sheet).startsWith("﻿ID;Tytuł;Autorzy;").contains(title);
    }

    @Test
    void shouldDownloadAnExcelSheet() throws Exception {
        byte[] sheet = mockMvc.perform(get("/api/books/backup").param("format", "XLSX"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(XLSX))
                .andExpect(header().string(
                                HttpHeaders.CONTENT_DISPOSITION,
                                matchesPattern("attachment; filename=\"books-\\d{8}-\\d{6}\\.xlsx\"")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(new String(sheet, 0, 2, StandardCharsets.US_ASCII)).isEqualTo("PK");
    }

    @Test
    void shouldAddBooksOfAHandMadeSheetOnlyOnceWhenItIsLoadedAgain() throws Exception {
        String title = "Z arkusza " + UUID.randomUUID();
        byte[] sheet = ("Lp.;Tytuł;Autor;Str.\n1;" + title + ";Jan Nowak;120\n").getBytes(StandardCharsets.UTF_8);

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(put("/api/books/backup").contentType("text/csv").content(sheet))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.restoredBooks").value(1))
                    .andExpect(jsonPath("$.books[0].title").value(title))
                    .andExpect(jsonPath("$.books[0].hasIsbn").value(false));
        }

        mockMvc.perform(get("/api/books").param("search", title))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBooks").value(1))
                .andExpect(jsonPath("$.entries[0].book.authors.names[0]").value("Jan Nowak"));
    }

    @Test
    void shouldKeepFilledDataWhenASheetWithEmptyCellsIsLoadedAgain() throws Exception {
        String title = "Puste komórki " + UUID.randomUUID();
        byte[] full = ("Lp.;Tytuł;Autor;Język;Oprawa;Str.;Data wydania;Seria;Część;Czytanie\n1;" + title
                        + ";Jan Nowak;polski;twarda;120;2023-08-23;Seria " + title + ";3;Przeczytana\n")
                .getBytes(StandardCharsets.UTF_8);
        byte[] emptied = ("Lp.;Tytuł;Autor;Język;Oprawa;Str.;Data wydania;Seria;Część;Czytanie\n1;" + title
                        + ";Jan Nowak;;;121;;;;\n")
                .getBytes(StandardCharsets.UTF_8);
        mockMvc.perform(put("/api/books/backup").contentType("text/csv").content(full))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/books/backup/changes")
                        .contentType("text/csv")
                        .content(emptied))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newBooks").value(0))
                .andExpect(jsonPath("$.replacesCovers").value(false))
                .andExpect(jsonPath("$.changedBooks.length()").value(1))
                .andExpect(jsonPath("$.changedBooks[0].title").value(title))
                .andExpect(jsonPath("$.changedBooks[0].parts.length()").value(1))
                .andExpect(jsonPath("$.changedBooks[0].parts[0]").value("PAGE_COUNT"));
        mockMvc.perform(put("/api/books/backup").contentType("text/csv").content(emptied))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/books").param("search", title))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBooks").value(1))
                .andExpect(
                        jsonPath("$.entries[0].book.details.edition.language").value("pl"))
                .andExpect(jsonPath("$.entries[0].book.details.edition.binding").value("HARDCOVER"))
                .andExpect(
                        jsonPath("$.entries[0].book.details.edition.pageCount").value(121))
                .andExpect(jsonPath("$.entries[0].book.details.edition.publicationDate")
                        .value("2023-08-23"))
                .andExpect(jsonPath("$.entries[0].book.details.series.part").value(3))
                .andExpect(jsonPath("$.entries[0].book.reading.status").value("FINISHED"));
    }

    @Test
    void shouldRefuseToTellTheChangesOfAFileThatIsNotABackup() throws Exception {
        mockMvc.perform(post("/api/books/backup/changes").contentType(ZIP).content(new byte[] {1, 2, 3}))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void shouldRejectArchiveThatIsNotABackup() throws Exception {
        mockMvc.perform(put("/api/books/backup").contentType(ZIP).content(new byte[] {1, 2, 3}))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.backup.format"));
    }
}
