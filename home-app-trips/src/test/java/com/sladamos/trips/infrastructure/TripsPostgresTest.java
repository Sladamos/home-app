package com.sladamos.trips.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.HostDatabase;
import com.sladamos.core.SharedHost;
import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsSeat;
import com.sladamos.trips.application.TripsSide;
import com.sladamos.trips.application.place.MarkPlaceCommand;
import com.sladamos.trips.application.place.PlaceMarks;
import com.sladamos.trips.application.place.PlaceService;
import com.sladamos.trips.application.place.PutPlaceCommand;
import com.sladamos.trips.application.trash.TripsTrashService;
import com.sladamos.trips.application.trip.ChangeTripCommand;
import com.sladamos.trips.application.trip.PutTripCommand;
import com.sladamos.trips.application.trip.TripChanges;
import com.sladamos.trips.application.trip.TripService;
import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import com.sladamos.trips.domain.exception.TripsUnavailableException;
import com.sladamos.trips.domain.place.PlaceDetails;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.PlaceSpot;
import com.sladamos.trips.domain.trash.TrashItem;
import com.sladamos.trips.domain.trash.TrashKind;
import com.sladamos.trips.domain.trip.TripDates;
import com.sladamos.trips.domain.trip.TripDetails;
import com.sladamos.trips.domain.trip.TripId;
import com.sladamos.trips.infrastructure.connection.TripsDataSource;
import com.sladamos.trips.infrastructure.connection.TripsDatabase;
import com.sladamos.trips.infrastructure.migration.TripsMigrations;
import com.sladamos.trips.infrastructure.persistence.ChangeParameters;
import com.sladamos.trips.infrastructure.persistence.JdbcPlaceRepository;
import com.sladamos.trips.infrastructure.persistence.JdbcTrashRepository;
import com.sladamos.trips.infrastructure.persistence.JdbcTripRepository;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class TripsPostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";

    private static final String OWNER_PASSWORD = "homeapp-test";

    private static final String OLA = "homeapp_guest_0a1b2c3d4e5f";

    private static final String KASIA = "homeapp_guest_ffffffffffff";

    private static final String GUEST_PASSWORD = "guest-test";

    private final Clock clock = Clock.systemDefaultZone();

    private TripsDatabase olaAtAdams;

    private TripService tripService;

    private PlaceService placeService;

    private TripsTrashService tripsTrashService;

    @BeforeAll
    static void prepareTheOwnersDatabaseWithTwoGuests() throws SQLException {
        executeAsSuperuser(
                "CREATE ROLE " + OWNER + " LOGIN CREATEROLE PASSWORD '" + OWNER_PASSWORD + "'",
                "GRANT CREATE ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + OWNER,
                "GRANT ALL ON SCHEMA public TO " + OWNER);
        executeAsOwner("CREATE SCHEMA finance", "CREATE TABLE finance.operation (id INTEGER PRIMARY KEY)");
        new TripsMigrations(ownerDataSource()).afterPropertiesSet();
        executeAsOwner(
                "CREATE ROLE " + OLA + " LOGIN PASSWORD '" + GUEST_PASSWORD + "'",
                "CREATE ROLE " + KASIA + " LOGIN PASSWORD '" + GUEST_PASSWORD + "'",
                "GRANT trips_shared TO " + OLA,
                "INSERT INTO trips.person (id, name, active) VALUES ('owner', 'Adam', TRUE), ('" + OLA
                        + "', 'Ola', TRUE)");
    }

    @BeforeEach
    void seatOlaAtAdamsTrips() {
        olaAtAdams = new TripsDatabase(ownerDataSource(), visiting(guestDataSource(OLA)), clock);
        JdbcClient jdbcClient = JdbcClient.create(new TripsDataSource(olaAtAdams));
        ChangeParameters changeParameters = new ChangeParameters();
        TripsChanges tripsChanges = new TripsChanges(olaAtAdams, clock);
        tripService = new TripService(new JdbcTripRepository(jdbcClient, changeParameters), tripsChanges);
        placeService =
                new PlaceService(new JdbcPlaceRepository(jdbcClient, changeParameters), tripService, tripsChanges);
        tripsTrashService = new TripsTrashService(new JdbcTrashRepository(jdbcClient, changeParameters), tripsChanges);
    }

    @Test
    void seatsAGuestWithTripsAtTheVisitedTripsUnderHerOwnLogin() {
        TripsSeat seat = olaAtAdams.seat();

        assertThat(seat.side()).isEqualTo(TripsSide.GUEST);
        assertThat(seat.me().value()).isEqualTo(OLA);
        assertThat(seat.hostName()).contains("Adam");
    }

    @Test
    void keepsAVisitorWithoutTripsAtHisOwnTrips() {
        DataSource kasiasOwn = ownerDataSource();
        TripsDatabase kasiaAtAdams = new TripsDatabase(kasiasOwn, visiting(guestDataSource(KASIA)), clock);

        assertThat(kasiaAtAdams.seat().side()).isEqualTo(TripsSide.OWN);
        assertThat(kasiaAtAdams.target()).isSameAs(kasiasOwn);
    }

    @Test
    void tellsThatTheVisitedTripsDoNotAnswer() {
        DataSource nowhere = new DriverManagerDataSource("jdbc:postgresql://127.0.0.1:1/none", OLA, GUEST_PASSWORD);
        TripsDatabase offline = new TripsDatabase(ownerDataSource(), visiting(nowhere), clock);

        assertThatThrownBy(offline::seat)
                .isInstanceOf(TripsUnavailableException.class)
                .hasMessage("trips.offline");
    }

    @Test
    void letsTheGuestAddAndChangeTripsSignedWithHerLogin() {
        TripId trip = addTrip("Wrocław");

        tripService.change(new ChangeTripCommand(
                trip, new TripChanges(Version.FIRST, Optional.empty(), Optional.empty(), Optional.of("Walentynki"))));

        JdbcTemplate owner = new JdbcTemplate(ownerDataSource());
        assertThat(owner.queryForObject("SELECT changed_by FROM trips.trip WHERE id = ?", String.class, trip.value()))
                .isEqualTo(OLA);
        assertThat(owner.queryForObject("SELECT note FROM trips.trip WHERE id = ?", String.class, trip.value()))
                .isEqualTo("Walentynki");
    }

    @Test
    void letsTheGuestMarkOnlyHerOwnWishes() {
        TripId trip = addTrip("Kraków");
        PlaceId wawel = new PlaceId(UUID.randomUUID());
        PlaceDetails details =
                new PlaceDetails(new TripText("Wawel"), Optional.empty(), new TripText(""), new TripLink(""));
        placeService.put(new PutPlaceCommand(wawel, trip, details, new PlaceSpot(Optional.empty(), 1)));

        placeService.mark(new MarkPlaceCommand(wawel, new PlaceMarks(Optional.of(true), Optional.empty())));

        JdbcTemplate owner = new JdbcTemplate(ownerDataSource());
        assertThat(owner.queryForObject(
                        "SELECT person_id FROM trips.wish WHERE place_id = ?", String.class, wawel.value()))
                .isEqualTo(OLA);
        assertThatThrownBy(() -> executeAsGuest("INSERT INTO trips.wish (place_id, person_id, wants, been) VALUES ('"
                        + wawel.value() + "', 'owner', TRUE, FALSE)"))
                .hasMessageContaining("row-level security");
    }

    @Test
    void refusesChangesSignedWithSomebodyElsesName() {
        TripId trip = addTrip("Gdańsk");

        assertThatThrownBy(() ->
                        executeAsGuest("UPDATE trips.trip SET changed_by = 'owner' WHERE id = '" + trip.value() + "'"))
                .hasMessageContaining("row-level security");
        assertThatThrownBy(() -> executeAsGuest("INSERT INTO trips.person (id, name) VALUES ('" + OLA + "x', 'X')"))
                .hasMessageContaining("permission denied");
    }

    @Test
    void letsTheGuestTrashButNeverDeleteAndKeepsHerOutOfOtherModules() {
        TripId trip = addTrip("Toruń");

        tripsTrashService.moveToTrash(new TrashItem(TrashKind.TRIP, trip.value()));

        assertThatThrownBy(tripsTrashService::empty)
                .isInstanceOf(TripsRuleViolationException.class)
                .hasMessage("trips.trash.ownerOnly");
        assertThatThrownBy(() -> executeAsGuest("DELETE FROM trips.trip")).hasMessageContaining("permission denied");
        assertThatThrownBy(() -> executeAsGuest("TRUNCATE trips.cost")).hasMessageContaining("permission denied");
        assertThatThrownBy(() -> executeAsGuest("SELECT * FROM finance.operation"))
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> executeAsGuest("CREATE TABLE trips.extra (id INTEGER)"))
                .hasMessageContaining("permission denied");
        assertThat(new JdbcTemplate(guestDataSource(OLA))
                        .queryForObject("SELECT COUNT(*) FROM trips.person", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void preparesTheRightsAgainWhenTheMigrationsRunOnceMore() throws SQLException {
        new TripsMigrations(ownerDataSource()).afterPropertiesSet();

        TripId trip = addTrip("Zakopane");

        assertThat(trip).isNotNull();
        assertThatThrownBy(() -> executeAsGuest("DELETE FROM trips.trip")).hasMessageContaining("permission denied");
    }

    private TripId addTrip(String place) {
        TripId trip = new TripId(UUID.randomUUID());
        TripDates dates = new TripDates(Optional.of(LocalDate.of(2099, 2, 13)), Optional.empty());
        tripService.put(new PutTripCommand(trip, new TripDetails(new TripText(place), dates, new TripText(""))));
        return trip;
    }

    private HostDatabase visiting(DataSource hostDataSource) {
        SharedHost host = new SharedHost("Adam", hostDataSource);
        return () -> Optional.of(host);
    }

    private static DataSource guestDataSource(String login) {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), login, GUEST_PASSWORD);
    }

    private static DataSource ownerDataSource() {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
    }

    private static void executeAsGuest(String... statements) throws SQLException {
        execute(DriverManager.getConnection(POSTGRES.getJdbcUrl(), OLA, GUEST_PASSWORD), statements);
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
}
