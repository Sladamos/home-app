package com.sladamos.core.module.choice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.TestModules;
import com.sladamos.core.module.choice.application.ModuleChoiceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Import(TestModules.class)
@DirtiesContext
class ModuleChoiceControllerTest {

    private static final String CHOICE = "/api/core/module-choice";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ModuleChoiceService moduleChoiceService;

    private RecordedModuleManager recordedModuleManager;

    @BeforeEach
    void installHomeApp() {
        recordedModuleManager = new RecordedModuleManager();
        moduleChoiceService.attach(recordedModuleManager);
    }

    @Test
    void listsTheModulesThatAreOnAndThoseToDownload() throws Exception {
        mockMvc.perform(get(CHOICE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.downloadableKnown").value(true))
                .andExpect(jsonPath("$.restartNeeded").value(false))
                .andExpect(jsonPath("$.modules", hasSize(3)))
                .andExpect(jsonPath("$.modules[0].id").value("books"))
                .andExpect(jsonPath("$.modules[0].chosen").value(true))
                .andExpect(jsonPath("$.modules[2].names.pl").value("Moduł organizer"))
                .andExpect(jsonPath("$.modules[2].installed").value(false))
                .andExpect(jsonPath("$.modules[2].chosen").value(false));
    }

    @Test
    void needsARestartOnlyWhileTheChoiceDiffersFromWhatRuns() throws Exception {
        mockMvc.perform(put(CHOICE + "/modules/organizer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[2].chosen").value(true))
                .andExpect(jsonPath("$.restartNeeded").value(true));

        mockMvc.perform(delete(CHOICE + "/modules/organizer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[2].chosen").value(false))
                .andExpect(jsonPath("$.restartNeeded").value(false));
    }

    @Test
    void neverTurnsOffTheLastModule() throws Exception {
        mockMvc.perform(delete(CHOICE + "/modules/finance")).andExpect(status().isOk());

        mockMvc.perform(delete(CHOICE + "/modules/books")).andExpect(status().isConflict());

        mockMvc.perform(get(CHOICE)).andExpect(jsonPath("$.modules[0].chosen").value(true));
    }

    @Test
    void turningOffAModuleThatIsOffChangesNothing() throws Exception {
        mockMvc.perform(delete(CHOICE + "/modules/organizer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restartNeeded").value(false));
    }

    @Test
    void startsHomeAppAgain() throws Exception {
        mockMvc.perform(put(CHOICE + "/restart")).andExpect(status().isAccepted());

        assertThat(recordedModuleManager.restarts()).isEqualTo(1);
    }
}
