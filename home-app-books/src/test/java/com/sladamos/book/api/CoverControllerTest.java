package com.sladamos.book.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CoverControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private UUID coverId;

    @BeforeEach
    void addBookWithCover() throws Exception {
        BookApiClient bookApiClient = new BookApiClient(mockMvc);
        UUID bookId = bookApiClient.addBook("Covered", "null");
        coverId = bookApiClient.uploadCover(bookId);
    }

    @Test
    void shouldServeThumbnailAndFullCoverAsCacheableJpeg() throws Exception {
        mockMvc.perform(get("/api/covers/" + coverId + "/thumbnail"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string(HttpHeaders.ETAG, "\"" + coverId + "-thumbnail\""))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("immutable")));
        mockMvc.perform(get("/api/covers/" + coverId + "/full"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"" + coverId + "-full\""));
    }

    @Test
    void shouldAnswerNotModifiedWhenBrowserHasTheCover() throws Exception {
        mockMvc.perform(get("/api/covers/" + coverId + "/thumbnail")
                        .header(HttpHeaders.IF_NONE_MATCH, "\"" + coverId + "-thumbnail\""))
                .andExpect(status().isNotModified());
    }

    @Test
    void shouldAnswerMissingCoverWithNotFound() throws Exception {
        mockMvc.perform(get("/api/covers/" + UUID.randomUUID() + "/full")).andExpect(status().isNotFound());
    }
}
