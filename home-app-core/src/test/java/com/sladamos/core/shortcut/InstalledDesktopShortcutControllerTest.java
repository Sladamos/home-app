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
@Import({TestModules.class, TestDesktop.class})
class InstalledDesktopShortcutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void putsTheShortcutOnTheDesktopAndRemovesItAgain() throws Exception {
        mockMvc.perform(get("/api/core/desktop-shortcut"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.onDesktop").value(false));

        mockMvc.perform(put("/api/core/desktop-shortcut"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onDesktop").value(true));
        mockMvc.perform(put("/api/core/desktop-shortcut"))
                .andExpect(jsonPath("$.onDesktop").value(true));

        mockMvc.perform(delete("/api/core/desktop-shortcut")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/core/desktop-shortcut")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/core/desktop-shortcut"))
                .andExpect(jsonPath("$.onDesktop").value(false));
    }
}
