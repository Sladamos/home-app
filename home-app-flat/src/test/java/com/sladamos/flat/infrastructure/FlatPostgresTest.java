package com.sladamos.flat.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sladamos.HomeApp;
import com.sladamos.flat.api.FlatApiClient;
import com.sladamos.flat.api.FlatTables;
import com.sladamos.flat.application.sharing.InvitationCodes;
import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import com.sladamos.flat.infrastructure.migration.FlatMigrations;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(
        classes = HomeApp.class,
        properties =
                "flat.sharing.url-template=jdbc:postgresql://{host}:{port}/{database}?prepareThreshold=0&sslmode=disable")
@AutoConfigureMockMvc
@Testcontainers
class FlatPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InvitationCodes invitationCodes;

    private FlatApiClient api;

    @BeforeEach
    void startEmpty() throws Exception {
        api = new FlatApiClient(mockMvc);
        api.remove("/sharing/connection");
        api.remove("/sharing/invitation");
        new FlatTables(jdbcTemplate).clear();
    }

    private String invitation() throws Exception {
        String answer = api.putJson("/sharing/invitation", "{\"name\":\"Ania\"}")
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(answer, "$.code");
    }

    private JdbcTemplate guestOf(String code) {
        SharedDatabaseAddress address = invitationCodes.read(code);
        return new JdbcTemplate(new DriverManagerDataSource(POSTGRES.getJdbcUrl(), address.user(), address.password()));
    }

    @Test
    void keepsEverythingAndReplacesItFromABackup() throws Exception {
        String id = api.addFlat("Kwiatowa 12");
        api.addPhoto(id);
        api.putJson("/flats/" + id + "/plan", api.layout(0)).andExpect(status().isOk());
        api.putJson("/flats/" + id + "/rating", "{\"stars\":4}").andExpect(status().isNoContent());
        byte[] file = api.read("/backup").andReturn().getResponse().getContentAsByteArray();

        api.putFile("/backup", file).andExpect(status().isNoContent());

        api.read("/flats")
                .andExpect(jsonPath("$[0].facts.size").value(48.5))
                .andExpect(jsonPath("$[0].visitAt").value("2026-12-28T11:00:00"))
                .andExpect(jsonPath("$[0].ratings.mine").value(4))
                .andExpect(jsonPath("$[0].photoIds", hasSize(1)))
                .andExpect(jsonPath("$[0].planned").value(true));
    }

    @Test
    void letsTheInvitedPersonWorkWithFlats() throws Exception {
        String code = invitation();
        api.addFlat("Kwiatowa 12");

        api.putJson("/sharing/connection", "{\"code\":\"" + code + "\",\"name\":\"Adam\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CONNECTED"))
                .andExpect(jsonPath("$.partnerName").value("Ania"));

        api.read("/flats").andExpect(jsonPath("$", hasSize(1)));
        String added = api.addFlat("Ogrodowa 31");
        api.putJson("/flats/" + added + "/rating", "{\"stars\":5}").andExpect(status().isNoContent());
        api.remove("/sharing/connection").andExpect(status().isOk());
        api.read("/flats")
                .andExpect(jsonPath("$[0].name").value("Ogrodowa 31"))
                .andExpect(jsonPath("$[0].ratings.partner").value(5));
        api.read("/sharing")
                .andExpect(jsonPath("$.invited").value(true))
                .andExpect(jsonPath("$.partnerName").value("Adam"));
    }

    @Test
    void showsTheInvitedPersonNothingButFlats() throws Exception {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS public.private_book (title TEXT)");
        JdbcTemplate guest = guestOf(invitation());

        assertThat(guest.queryForObject("SELECT COUNT(*) FROM flat.flat", Integer.class))
                .isZero();
        assertThatThrownBy(() -> guest.queryForList("SELECT * FROM public.private_book"))
                .rootCause()
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> guest.execute("DROP TABLE flat.flat"))
                .rootCause()
                .hasMessageContaining("must be owner");
        assertThatThrownBy(() -> guest.execute("CREATE TABLE flat.mine (id INT)"))
                .rootCause()
                .hasMessageContaining("permission denied");
    }

    @Test
    void takesTheInvitationBack() throws Exception {
        JdbcTemplate firstGuest = guestOf(invitation());
        JdbcTemplate secondGuest = guestOf(invitation());

        assertThatThrownBy(() -> firstGuest.queryForList("SELECT 1")).isNotNull();
        secondGuest.queryForList("SELECT id FROM flat.flat");
        api.remove("/sharing/invitation").andExpect(status().isOk());
        assertThatThrownBy(() -> secondGuest.queryForList("SELECT 1")).isNotNull();
        api.read("/sharing").andExpect(jsonPath("$.invited").value(false));
    }

    @Test
    void keepsTheInvitationAfterTheNextStart() throws Exception {
        JdbcTemplate guest = guestOf(invitation());

        new FlatMigrations(dataSource).afterPropertiesSet();

        guest.queryForList("SELECT id FROM flat.flat");
    }

    @Test
    void protectsEveryTableFromThePublicApiOfTheCloud() {
        List<String> unprotected = jdbcTemplate.queryForList(
                "SELECT tablename FROM pg_tables WHERE NOT rowsecurity"
                        + " AND (schemaname = 'flat' OR tablename = 'flyway_flat_history')",
                String.class);

        assertThat(unprotected).isEmpty();
    }
}
