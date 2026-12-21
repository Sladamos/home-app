package com.sladamos.flat.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.flat.infrastructure.migration.FlatMigrations;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class FlatSharingControllerTest {

    private static final String HER_USER = "her";

    private static final String HER_PASSWORD = "secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String herDatabase = "her-" + UUID.randomUUID();

    private JdbcTemplate herJdbcTemplate;

    private FlatApiClient api;

    @BeforeEach
    void prepareHerComputer() {
        new FlatTables(jdbcTemplate).clear();
        api = new FlatApiClient(mockMvc);
        DriverManagerDataSource herDataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + herDatabase + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                HER_USER,
                HER_PASSWORD);
        new FlatMigrations(herDataSource).afterPropertiesSet();
        herJdbcTemplate = new JdbcTemplate(herDataSource);
        herJdbcTemplate.update("INSERT INTO flat.person (role, name) VALUES ('OWNER', 'Ania')");
    }

    @AfterEach
    void returnToOwnDatabase() throws Exception {
        api.remove("/sharing/connection");
    }

    private String code(String password) {
        String address = "{\"host\":\"localhost\",\"port\":5432,\"database\":\"" + herDatabase + "\",\"user\":\""
                + HER_USER + "\",\"password\":\"" + password + "\"}";
        return Base64.getUrlEncoder().withoutPadding().encodeToString(address.getBytes(StandardCharsets.UTF_8));
    }

    private String connection(String code) {
        return "{\"code\":\"" + code + "\",\"name\":\"Adam\"}";
    }

    @Test
    void startsWithOwnFlats() throws Exception {
        api.read("/sharing")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OWN"))
                .andExpect(jsonPath("$.invitationsAvailable").value(false))
                .andExpect(jsonPath("$.invited").value(false));
    }

    @Test
    void switchesToHerFlatsAndBackWithoutARestart() throws Exception {
        api.addFlat("Moje");

        api.putJson("/sharing/connection", connection(code(HER_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CONNECTED"))
                .andExpect(jsonPath("$.partnerName").value("Ania"));
        api.read("/flats").andExpect(jsonPath("$", hasSize(0)));
        String shared = api.addFlat("Nasze");
        api.putJson("/flats/" + shared + "/rating", "{\"stars\":4}").andExpect(status().isNoContent());
        herJdbcTemplate.update("INSERT INTO flat.rating (flat_id, person, stars) VALUES (?, 'OWNER', 2)", shared);

        api.read("/flats")
                .andExpect(jsonPath("$[*].name", contains("Nasze")))
                .andExpect(jsonPath("$[0].ratings.mine").value(4))
                .andExpect(jsonPath("$[0].ratings.partner").value(2));
        api.remove("/sharing/connection")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OWN"));
        api.read("/flats").andExpect(jsonPath("$[*].name", contains("Moje")));
    }

    @Test
    void staysWithOwnFlatsWhenTheCodeDoesNotWork() throws Exception {
        api.addFlat("Moje");

        api.putJson("/sharing/connection", connection("to-nie-jest-kod"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.sharing.code"));
        api.putJson("/sharing/connection", connection(code("wrong")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.sharing.refused"));

        api.read("/sharing").andExpect(jsonPath("$.state").value("OWN"));
        api.read("/flats").andExpect(jsonPath("$[*].name", contains("Moje")));
    }

    @Test
    void waitsForTheOtherComputerToBeUpdated() throws Exception {
        herJdbcTemplate.update("UPDATE flat.database_version SET version = 0");

        api.putJson("/sharing/connection", connection(code(HER_PASSWORD)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.sharing.outdated"));
    }

    @Test
    void doesNotReplaceSharedFlatsWithABackup() throws Exception {
        byte[] file = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.putJson("/sharing/connection", connection(code(HER_PASSWORD))).andExpect(status().isOk());

        api.putFile("/backup", file)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.backup.shared"));
    }

    @Test
    void cannotInviteToADatabaseOnThisComputer() throws Exception {
        api.putJson("/sharing/invitation", "{\"name\":\"Ania\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.sharing.local"));
    }
}
