package com.sladamos.finance;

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
class FinanceModuleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void showsFinanceAmongTheModulesWithADollarInTeal() throws Exception {
        mockMvc.perform(get("/api/core/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("finance"))
                .andExpect(jsonPath("$[0].path").value("/finance"))
                .andExpect(jsonPath("$[0].icon").value("dollar"))
                .andExpect(jsonPath("$[0].accent").value("teal"))
                .andExpect(jsonPath("$[0].names.pl").value("Finanse"))
                .andExpect(jsonPath("$[0].names.en").value("Finance"));
    }

    @Test
    void opensFinanceWhenItIsTheOnlyModule() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location", "/finance/"));
    }

    @Test
    void createsNoSchemaWhileItKeepsNoData() {
        List<String> schemas = jdbcTemplate.queryForList(
                "SELECT schema_name FROM information_schema.schemata WHERE LOWER(schema_name) = 'finance'",
                String.class);

        assertThat(schemas).isEmpty();
    }

    @Test
    void createsNoTablesWhileItKeepsNoData() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE LOWER(table_schema) NOT IN ('information_schema', 'pg_catalog')",
                String.class);

        assertThat(tables).isEmpty();
    }
}
