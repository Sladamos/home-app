package com.sladamos.core.module.choice;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class NoModuleChoiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void offersNoChoiceWhenHomeAppWasNotInstalled() throws Exception {
        mockMvc.perform(get("/api/core/module-choice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.modules", hasSize(0)));
        mockMvc.perform(put("/api/core/module-choice/modules/finance")).andExpect(status().isConflict());
        mockMvc.perform(put("/api/core/module-choice/restart")).andExpect(status().isConflict());
    }
}
