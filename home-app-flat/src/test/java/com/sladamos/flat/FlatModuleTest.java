package com.sladamos.flat;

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
class FlatModuleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void showsItselfAmongTheModulesWithAHomeInBlue() throws Exception {
        mockMvc.perform(get("/api/core/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("flat"))
                .andExpect(jsonPath("$[0].path").value("/flat"))
                .andExpect(jsonPath("$[0].icon").value("home"))
                .andExpect(jsonPath("$[0].accent").value("blue"))
                .andExpect(jsonPath("$[0].names.pl").value("Mieszkanie"))
                .andExpect(jsonPath("$[0].names.en").value("Flat"));
    }

    @Test
    void opensWhenItIsTheOnlyModule() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location", "/flat/"));
    }

    @Test
    void leavesNothingButItsHistoryOutsideItsSchema() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables"
                        + " WHERE LOWER(table_schema) NOT IN ('information_schema', 'pg_catalog', 'flat')",
                String.class);

        assertThat(tables).containsExactly("flyway_flat_history");
    }
}
