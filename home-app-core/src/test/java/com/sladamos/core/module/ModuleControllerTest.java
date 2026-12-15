package com.sladamos.core.module;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.TestModules;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Import(TestModules.class)
class ModuleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsTheInstalledModulesWithTheirNamesInBothLanguages() throws Exception {
        mockMvc.perform(get("/api/core/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("books"))
                .andExpect(jsonPath("$[0].path").value("/books"))
                .andExpect(jsonPath("$[0].icon").value("book"))
                .andExpect(jsonPath("$[0].accent").value("violet"))
                .andExpect(jsonPath("$[0].names.pl").value("Biblioteka"))
                .andExpect(jsonPath("$[1].id").value("finance"))
                .andExpect(jsonPath("$[1].icon").value("dollar"))
                .andExpect(jsonPath("$[1].accent").value("teal"))
                .andExpect(jsonPath("$[1].names.en").value("Finance"));
    }

    @Test
    void opensTheFirstModuleAtTheRootAddress() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location", "/books/"));
    }

    @Test
    void opensTheSettingsOfTheFirstModule() throws Exception {
        mockMvc.perform(get("/settings"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/books/settings"));
    }
}
