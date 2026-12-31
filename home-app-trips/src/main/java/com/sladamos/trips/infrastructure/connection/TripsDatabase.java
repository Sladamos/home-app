package com.sladamos.trips.infrastructure.connection;

import com.sladamos.core.HostDatabase;
import com.sladamos.core.SharedHost;
import com.sladamos.trips.application.TripsConnection;
import com.sladamos.trips.application.TripsSeat;
import com.sladamos.trips.application.TripsSide;
import com.sladamos.trips.domain.exception.TripsUnavailableException;
import com.sladamos.trips.domain.person.PersonId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Decides, for every query about trips, whether it goes to this computer's database or to the visited one. */
@Component
public class TripsDatabase implements TripsConnection {

    private static final Logger log = LoggerFactory.getLogger(TripsDatabase.class);

    private static final int NEEDED_VERSION = 1;

    private static final Duration KEPT_ANSWER = Duration.ofSeconds(20);

    private static final String SHARING_CHECK = "SELECT current_user AS login, EXISTS (SELECT 1 FROM pg_auth_members m"
            + " JOIN pg_roles shared ON shared.oid = m.roleid JOIN pg_roles member ON member.oid = m.member"
            + " WHERE shared.rolname = 'trips_shared' AND member.rolname = current_user) AS shared";

    private static final String VERSION_CHECK = "SELECT MAX(version) FROM trips.database_version";

    private final DataSource ownDataSource;
    private final HostDatabase hostDatabase;
    private final Clock clock;
    private final AtomicReference<Optional<HostAnswer>> lastAnswer = new AtomicReference<>(Optional.empty());

    public TripsDatabase(DataSource ownDataSource, HostDatabase hostDatabase, @Qualifier("tripsClock") Clock clock) {
        this.ownDataSource = ownDataSource;
        this.hostDatabase = hostDatabase;
        this.clock = clock;
    }

    @Override
    public TripsSeat seat() {
        Optional<SharedHost> host = hostDatabase.current();
        if (host.isEmpty()) {
            return new TripsSeat(TripsSide.OWN, PersonId.OWNER, Optional.empty());
        }
        HostAnswer answer = answerOf(host.get());
        if (!answer.reachable()) {
            throw new TripsUnavailableException("trips.offline");
        }
        if (answer.login().isEmpty()) {
            return new TripsSeat(TripsSide.OWN, PersonId.OWNER, Optional.empty());
        }
        PersonId me = new PersonId(answer.login().get());
        return new TripsSeat(TripsSide.GUEST, me, Optional.of(host.get().name()));
    }

    public DataSource target() {
        Optional<SharedHost> host = hostDatabase.current();
        if (host.isEmpty()) {
            return ownDataSource;
        }
        HostAnswer answer = answerOf(host.get());
        if (!answer.reachable()) {
            throw new TripsUnavailableException("trips.offline");
        }
        return answer.login().isPresent() ? host.get().dataSource() : ownDataSource;
    }

    private HostAnswer answerOf(SharedHost host) {
        Instant now = clock.instant();
        Optional<HostAnswer> kept = lastAnswer
                .get()
                .filter(answer -> answer.dataSource() == host.dataSource())
                .filter(answer -> answer.askedAt().plus(KEPT_ANSWER).isAfter(now));
        if (kept.isPresent()) {
            return kept.get();
        }
        HostAnswer fresh = ask(host.dataSource(), now);
        lastAnswer.set(Optional.of(fresh));
        return fresh;
    }

    private HostAnswer ask(DataSource hostDataSource, Instant now) {
        try {
            JdbcClient hostClient = JdbcClient.create(hostDataSource);
            Optional<String> login = hostClient
                    .sql(SHARING_CHECK)
                    .query((row, number) ->
                            row.getBoolean("shared") ? Optional.of(row.getString("login")) : Optional.<String>empty())
                    .single();
            if (login.isPresent()) {
                Integer version =
                        hostClient.sql(VERSION_CHECK).query(Integer.class).single();
                login = version != null && version >= NEEDED_VERSION ? login : Optional.empty();
            }
            return new HostAnswer(hostDataSource, now, true, login);
        } catch (DataAccessException exception) {
            log.warn("The visited trips do not answer: {}", exception.getMessage());
            return new HostAnswer(hostDataSource, now, false, Optional.empty());
        }
    }
}
