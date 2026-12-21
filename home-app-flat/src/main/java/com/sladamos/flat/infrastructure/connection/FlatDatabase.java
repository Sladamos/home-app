package com.sladamos.flat.infrastructure.connection;

import com.sladamos.flat.application.sharing.FlatConnection;
import com.sladamos.flat.application.sharing.SharedConnectionState;
import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import com.sladamos.flat.domain.person.Person;
import com.zaxxer.hikari.HikariDataSource;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.springframework.stereotype.Component;

/** Every query about flats goes through one data source, whose target is changed while HomeApp runs. */
@Component
public class FlatDatabase implements FlatConnection, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(FlatDatabase.class);

    private static final int NEEDED_VERSION = 1;

    private final DataSource ownDataSource;
    private final SharedDataSourceFactory sharedDataSourceFactory;
    private final DelegatingDataSource usedDataSource;
    private final AtomicReference<Optional<HikariDataSource>> shared = new AtomicReference<>(Optional.empty());

    public FlatDatabase(DataSource ownDataSource, SharedDataSourceFactory sharedDataSourceFactory) {
        this.ownDataSource = ownDataSource;
        this.sharedDataSourceFactory = sharedDataSourceFactory;
        this.usedDataSource = new DelegatingDataSource(ownDataSource);
    }

    public DataSource dataSource() {
        return usedDataSource;
    }

    @Override
    public Person currentPerson() {
        return shared.get().isPresent() ? Person.GUEST : Person.OWNER;
    }

    @Override
    public SharedConnectionState state() {
        return shared.get().map(this::stateOf).orElse(SharedConnectionState.OWN);
    }

    @Override
    public void connect(SharedDatabaseAddress address) {
        DataSource checked = sharedDataSourceFactory.single(address);
        SharedConnectionState state = stateOf(checked);
        if (state == SharedConnectionState.OUTDATED) {
            throw new FlatRuleViolationException("flat.sharing.outdated");
        }
        if (state == SharedConnectionState.UNREACHABLE) {
            throw new FlatRuleViolationException("flat.sharing.refused");
        }
        use(address);
    }

    public void use(SharedDatabaseAddress address) {
        HikariDataSource pool = sharedDataSourceFactory.pool(address);
        usedDataSource.setTargetDataSource(pool);
        replaceShared(Optional.of(pool));
    }

    @Override
    public void disconnect() {
        usedDataSource.setTargetDataSource(ownDataSource);
        replaceShared(Optional.empty());
    }

    @Override
    public void destroy() {
        disconnect();
    }

    private void replaceShared(Optional<HikariDataSource> next) {
        Optional<HikariDataSource> previous = shared.getAndSet(next);
        previous.ifPresent(HikariDataSource::close);
    }

    private SharedConnectionState stateOf(DataSource dataSource) {
        try {
            Integer version = new JdbcTemplate(dataSource)
                    .queryForObject("SELECT version FROM flat.database_version", Integer.class);
            return version != null && version >= NEEDED_VERSION
                    ? SharedConnectionState.CONNECTED
                    : SharedConnectionState.OUTDATED;
        } catch (DataAccessException exception) {
            log.warn("The shared flats do not answer: {}", exception.getMessage());
            return SharedConnectionState.UNREACHABLE;
        }
    }
}
