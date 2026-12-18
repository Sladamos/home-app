package com.sladamos.core.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.TestModules;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Import({TestModules.class, TestBackups.class})
class WholeBackupControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void putsTheBackupOfEveryModuleIntoOneFile() throws Exception {
        byte[] file = mockMvc.perform(get("/api/core/backup"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andExpect(header().string(
                                "Content-Disposition",
                                matchesPattern("attachment; filename=\"homeapp-\\d{8}-\\d{6}\\.zip\"")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(filesIn(file))
                .containsExactly(
                        Map.entry("books-20261218-120000.zip", "everything in books"),
                        Map.entry("finance-20261218-120000.json", "everything in finance"));
    }

    private Map<String, String> filesIn(byte[] file) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                files.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return files;
    }
}
