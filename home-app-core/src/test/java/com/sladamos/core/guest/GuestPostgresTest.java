package com.sladamos.core.guest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ModuleLook;
import com.sladamos.core.ModuleNames;
import com.sladamos.core.ShareableModule;
import com.sladamos.core.SharedHost;
import com.sladamos.core.guest.application.ChangeGuestCommand;
import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.GuestName;
import com.sladamos.core.guest.application.GuestRepository;
import com.sladamos.core.guest.application.GuestService;
import com.sladamos.core.guest.application.HostConnectionService;
import com.sladamos.core.guest.application.HostState;
import com.sladamos.core.guest.application.HostView;
import com.sladamos.core.guest.application.PutGuestCommand;
import com.sladamos.core.guest.application.SharedGuestService;
import com.sladamos.core.guest.infrastructure.EncodedGuestCodes;
import com.sladamos.core.guest.infrastructure.GuestConfiguration;
import com.sladamos.core.guest.infrastructure.GuestHostLink;
import com.sladamos.core.guest.infrastructure.PostgresGuestLogins;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

@Testcontainers
class GuestPostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";

    private static final String OWNER_PASSWORD = "homeapp-test";

    private static final UUID OLA = UUID.randomUUID();

    private final EncodedGuestCodes guestCodes =
            new EncodedGuestCodes(JsonMapper.builder().build());

    private GuestService guestService;

    private SharedGuestService sharedGuestService;

    @BeforeAll
    static void prepareADatabaseWithASharedSchema() throws SQLException {
        executeAsSuperuser(
                "CREATE ROLE " + OWNER + " LOGIN CREATEROLE PASSWORD '" + OWNER_PASSWORD + "'",
                "GRANT CREATE ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + OWNER,
                "GRANT ALL ON SCHEMA public TO " + OWNER);
        executeAsOwner(
                "CREATE SCHEMA trips",
                "CREATE TABLE trips.trip (id INTEGER PRIMARY KEY, place TEXT)",
                "INSERT INTO trips.trip VALUES (1, 'Wrocław')",
                "CREATE SCHEMA finance",
                "CREATE TABLE finance.operation (id INTEGER PRIMARY KEY, amount INTEGER)",
                "CREATE ROLE trips_shared NOLOGIN",
                "GRANT USAGE ON SCHEMA trips TO trips_shared",
                "GRANT SELECT, INSERT, UPDATE ON trips.trip TO trips_shared");
    }

    @BeforeEach
    void startWithoutGuests() throws SQLException {
        DataSource ownerDataSource = ownerDataSource();
        GuestConfiguration guestConfiguration = new GuestConfiguration();
        PostgresGuestLogins guestLogins = guestConfiguration.guestLogins(ownerDataSource);
        GuestRepository guestRepository = guestConfiguration.guestRepository(ownerDataSource);
        guestRepository.all().forEach(guest -> {
            guestLogins.close(guest.login());
            guestRepository.remove(guest.id());
        });
        guestService = new GuestService(
                guestRepository, guestLogins, guestCodes, List.of(tripsShared()), List.of(tripsModule()));
        sharedGuestService = new SharedGuestService(guestRepository, guestLogins);
        guestService.nameHost(new GuestName("Adam"));
    }

    @Test
    void theGuestReadsTheSharedSchemaAndNothingElse() {
        DataSource guest = guestDataSource(invitedOla());

        JdbcTemplate asGuest = new JdbcTemplate(guest);

        assertThat(asGuest.queryForObject("SELECT place FROM trips.trip WHERE id = 1", String.class))
                .isEqualTo("Wrocław");
        assertThatThrownBy(() -> asGuest.queryForList("SELECT * FROM finance.operation"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> asGuest.queryForList("SELECT * FROM home_app.guest"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> asGuest.execute("CREATE TABLE trips.mine (id INTEGER)"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> asGuest.execute("DELETE FROM trips.trip")).hasMessageContaining("permission denied");
    }

    @Test
    void blockingShutsTheDoorAndUnblockingOpensItForTheSameCode() {
        GuestCode code = invitedOla();

        guestService.change(new ChangeGuestCommand(OLA, Optional.empty(), Optional.empty(), Optional.of(true)));
        boolean whileBlocked = answers(code);
        guestService.change(new ChangeGuestCommand(OLA, Optional.empty(), Optional.empty(), Optional.of(false)));

        assertThat(whileBlocked).isFalse();
        assertThat(answers(code)).isTrue();
    }

    @Test
    void aNewCodeLocksTheOldOneOut() {
        GuestCode old = invitedOla();

        GuestCode fresh = guestCodes.read(guestService.newCode(OLA).code());

        assertThat(answers(old)).isFalse();
        assertThat(answers(fresh)).isTrue();
    }

    @Test
    void takingTheModuleBackTakesTheRights() {
        GuestCode code = invitedOla();

        guestService.change(new ChangeGuestCommand(OLA, Optional.empty(), Optional.of(Set.of()), Optional.empty()));

        assertThatThrownBy(() -> new JdbcTemplate(guestDataSource(code)).queryForList("SELECT * FROM trips.trip"))
                .hasMessageContaining("permission denied");
        assertThat(sharedGuestService.guestsOf("trips")).isEmpty();
    }

    @Test
    void removingTheGuestDropsTheLogin() {
        GuestCode code = invitedOla();

        guestService.remove(OLA);

        assertThat(answers(code)).isFalse();
        Integer roles = new JdbcTemplate(ownerDataSource())
                .queryForObject("SELECT COUNT(*) FROM pg_roles WHERE rolname LIKE 'homeapp_guest_%'", Integer.class);
        assertThat(roles).isZero();
    }

    @Test
    void theGuestComputerConnectsWithTheCode() {
        GuestCode code = invitedOla();
        GuestHostLink guestHostLink = new GuestHostLink("jdbc:postgresql://{host}:{port}/{database}");
        HostConnectionService hostConnectionService =
                new HostConnectionService(guestCodes, new RememberedHostCode(), guestHostLink);

        HostView view = hostConnectionService.connect(guestCodes.write(code));
        SharedHost host = guestHostLink.current().orElseThrow();

        assertThat(view.state()).isEqualTo(HostState.CONNECTED);
        assertThat(host.name()).isEqualTo("Adam");
        assertThat(new JdbcTemplate(host.dataSource()).queryForObject("SELECT COUNT(*) FROM trips.trip", Integer.class))
                .isEqualTo(1);
        guestHostLink.drop();
    }

    @Test
    void theModuleLearnsTheLoginOfItsGuest() {
        invitedOla();

        assertThat(sharedGuestService.guestsOf("trips")).singleElement().satisfies(guest -> assertThat(guest.login())
                .startsWith("homeapp_guest_"));
    }

    private GuestCode invitedOla() {
        guestService.put(new PutGuestCommand(OLA, new GuestName("Ola"), Set.of("trips")));
        GuestCode written = guestCodes.read(guestService.newCode(OLA).code());
        GuestAddress address = written.address();
        GuestAddress reachable = new GuestAddress(
                POSTGRES.getHost(),
                POSTGRES.getMappedPort(5432),
                address.database(),
                address.user(),
                address.password());
        return new GuestCode(reachable, written.hostName());
    }

    private boolean answers(GuestCode code) {
        try {
            new JdbcTemplate(guestDataSource(code)).queryForObject("SELECT 1", Integer.class);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static DataSource guestDataSource(GuestCode code) {
        GuestAddress address = code.address();
        String url = "jdbc:postgresql://" + address.host() + ":" + address.port() + "/" + address.database();
        return new DriverManagerDataSource(url, address.user(), address.password());
    }

    private static DataSource ownerDataSource() {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
    }

    private static void executeAsSuperuser(String... statements) throws SQLException {
        execute(
                DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()),
                statements);
    }

    private static void executeAsOwner(String... statements) throws SQLException {
        execute(DriverManager.getConnection(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD), statements);
    }

    private static void execute(Connection connection, String... statements) throws SQLException {
        try (connection;
                Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private static ShareableModule tripsShared() {
        return new ShareableModule() {
            @Override
            public String moduleId() {
                return "trips";
            }

            @Override
            public String sharedRole() {
                return "trips_shared";
            }
        };
    }

    private static HomeAppModule tripsModule() {
        ModuleDescription description =
                new ModuleDescription("trips", new ModuleLook("map", "coral"), new ModuleNames("Wycieczki", "Trips"));
        return () -> description;
    }
}
