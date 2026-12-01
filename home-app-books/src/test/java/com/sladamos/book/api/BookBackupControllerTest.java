package com.sladamos.book.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
            String body = mockMvc.perform(
                            put("/api/books/backup").contentType(ZIP).content(backup))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            assertThat(body).matches("\\{\"restoredBooks\":[1-9]\\d*}");
        }

        bookApiClient.book(id).andExpect(jsonPath("$.title").value("Original title"));
    }

    @Test
    void shouldRejectArchiveThatIsNotABackup() throws Exception {
        mockMvc.perform(put("/api/books/backup").contentType(ZIP).content(new byte[] {1, 2, 3}))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.backup.format"));
    }
}
