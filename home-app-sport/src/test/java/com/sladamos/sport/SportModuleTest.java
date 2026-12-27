package com.sladamos.sport;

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
class SportModuleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void showsSportAmongTheModulesWithAPulseInGreen() throws Exception {
        mockMvc.perform(get("/api/core/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("sport"))
                .andExpect(jsonPath("$[0].path").value("/sport"))
                .andExpect(jsonPath("$[0].icon").value("pulse"))
                .andExpect(jsonPath("$[0].accent").value("green"))
                .andExpect(jsonPath("$[0].names.pl").value("Sport"))
                .andExpect(jsonPath("$[0].names.en").value("Sport"));
    }

    @Test
    void opensSportWhenItIsTheOnlyModule() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location", "/sport/"));
    }

    @Test
    void keepsItsTablesInItsOwnSchema() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables WHERE LOWER(table_schema) = 'sport'",
                String.class);

        assertThat(tables)
                .containsExactlyInAnyOrder(
                        "swim",
                        "weight",
                        "blood_pressure",
                        "exercise",
                        "training_plan",
                        "plan_day",
                        "plan_exercise",
                        "workout",
                        "workout_exercise",
                        "workout_set",
                        "track",
                        "route",
                        "trip",
                        "cruise",
                        "cruise_waypoint",
                        "logbook_entry",
                        "setting");
    }

    @Test
    void leavesNothingButItsHistoryOutsideItsSchema() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables"
                        + " WHERE LOWER(table_schema) NOT IN ('information_schema', 'pg_catalog', 'sport')",
                String.class);

        assertThat(tables).containsExactly("flyway_sport_history");
    }
}
