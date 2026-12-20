package com.sladamos.organizer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerModuleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void showsTheOrganizerAmongTheModulesWithACalendarInAmber() throws Exception {
        mockMvc.perform(get("/api/core/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("organizer"))
                .andExpect(jsonPath("$[0].path").value("/organizer"))
                .andExpect(jsonPath("$[0].icon").value("calendar"))
                .andExpect(jsonPath("$[0].accent").value("amber"))
                .andExpect(jsonPath("$[0].names.pl").value("Organizer"))
                .andExpect(jsonPath("$[0].names.en").value("Organizer"));
    }

    @Test
    void opensTheOrganizerWhenItIsTheOnlyModule() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location", "/organizer/"));
    }

    @Test
    void keepsItsTablesInItsOwnSchema() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables WHERE LOWER(table_schema) = 'organizer'",
                String.class);

        assertThat(tables)
                .containsExactlyInAnyOrder(
                        "task",
                        "task_completion",
                        "shown_reminder",
                        "reminder_setting",
                        "phone_task",
                        "warranty",
                        "warranty_proof",
                        "shown_warranty_reminder",
                        "equipment",
                        "equipment_entry",
                        "sticky_note",
                        "note_page",
                        "note_page_content",
                        "note_picture",
                        "note_drawing",
                        "checklist",
                        "checklist_item");
    }

    @Test
    void leavesNothingButItsHistoryOutsideItsSchema() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables"
                        + " WHERE LOWER(table_schema) NOT IN ('information_schema', 'pg_catalog', 'organizer')",
                String.class);

        assertThat(tables).containsExactly("flyway_organizer_history");
    }
}
