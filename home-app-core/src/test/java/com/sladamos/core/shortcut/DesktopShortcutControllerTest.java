package com.sladamos.core.shortcut;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class DesktopShortcutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void offersNoShortcutWhenHomeAppWasNotInstalled() throws Exception {
        mockMvc.perform(get("/api/core/desktop-shortcut"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.onDesktop").value(false));
    }

    @Test
    void refusesToPutOrRemoveAShortcutWhenHomeAppWasNotInstalled() throws Exception {
        mockMvc.perform(put("/api/core/desktop-shortcut")).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/core/desktop-shortcut")).andExpect(status().isConflict());
    }
}
