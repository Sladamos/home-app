package com.sladamos.core.backup;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.core.TestModules;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Import(TestModules.class)
class IncompleteWholeBackupTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ModuleBackup moduleBackup;

    @Test
    void namesTheModuleWhoseBackupFailedInsteadOfLeavingItOut() throws Exception {
        when(moduleBackup.moduleId()).thenReturn("books");
        when(moduleBackup.create()).thenThrow(new IllegalStateException("The storage does not answer"));

        mockMvc.perform(get("/api/core/backup"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.moduleId").value("books"))
                .andExpect(jsonPath("$.messageKey").value("settings.backup.failed"));
    }

    @Test
    void namesTheModuleThatIsTooOldToBeBackedUp() throws Exception {
        when(moduleBackup.moduleId()).thenReturn("books");
        when(moduleBackup.create()).thenReturn(new ModuleBackupFile("books.zip", new byte[] {1}));

        mockMvc.perform(get("/api/core/backup"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.moduleId").value("finance"))
                .andExpect(jsonPath("$.messageKey").value("settings.backup.outdated"));
    }
}
