package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BookScannerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldTellThatThePhoneScannerNeedsTheCloudLibrary() throws Exception {
        mockMvc.perform(get("/api/books/scanner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.phoneAppUrl").value("https://example.org/phone-app"));
        mockMvc.perform(put("/api/books/scanner/sessions/" + UUID.randomUUID()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messageKey").value("scanner.unavailable"));
    }
}
